[CmdletBinding()]
param([string]$SdkRoot,[string]$JavaHome,[string]$Serial,
      [ValidateRange(3,60)][int]$CommandTimeoutSeconds=10,[switch]$RequireDevice,[switch]$PassThru,[switch]$HostOnly)
$script:ProjectRoot=Split-Path $PSScriptRoot
. (Join-Path $PSScriptRoot 'test-common.ps1')
$script:ReportDir=New-ReportDirectory 'environment'
$result=[ordered]@{ Ready=$false; HostReady=$false; DeviceReady=$false; Errors=@(); Warnings=@(); Serial=$null; Probes=@{}; ReportDirectory=$script:ReportDir }
try {
    $sdk=Find-AndroidSdk $SdkRoot; $java=Find-JavaHome $JavaHome
    $result.SdkRoot=$sdk; $result.JavaHome=$java
    $result.Probes.Wrapper=(Test-Path (Join-Path $script:ProjectRoot 'gradlew.bat')) -and (Test-Path (Join-Path $script:ProjectRoot 'gradle/wrapper/gradle-wrapper.jar'))
    $result.Probes.Platform37=(Test-Path (Join-Path $sdk 'platforms/android-37/android.jar')) -or (Test-Path (Join-Path $sdk 'platforms/android-37.0/android.jar'))
    $result.Probes.BuildTools=@(Get-ChildItem (Join-Path $sdk 'build-tools') -Directory -ErrorAction SilentlyContinue | Where-Object {
        (Test-Path (Join-Path $_.FullName 'aapt2.exe')) -and (Test-Path (Join-Path $_.FullName 'apksigner.bat')) -and (Test-Path (Join-Path $_.FullName 'zipalign.exe'))
    }).Count -gt 0
    if(-not $result.Probes.BuildTools) { throw 'Android build-tools (aapt2/apksigner/zipalign) eksik.' }
    if(-not $result.Probes.Wrapper -or -not $result.Probes.Platform37) { throw 'Gradle Wrapper veya Android SDK platform 37 eksik.' }
    $j=Invoke-Bounded (Join-Path $java 'bin/java.exe') @('-version') -Seconds $CommandTimeoutSeconds
    $result.Probes.JavaVersion=(Get-RunText $j).Trim()
    if($j.TimedOut -or $j.ExitCode -ne 0) { throw 'JDK yanit vermiyor.' }
    $result.HostReady=$true
    if($HostOnly) {
        $result.Ready=$true
        $result | ConvertTo-Json -Depth 8 | Set-Content -Encoding UTF8 (Join-Path $script:ReportDir 'environment.json')
        if($PassThru) { [pscustomobject]$result }
        return
    }
    $memory=[LocalTests.ProcessJob]::ReadMemory()
    $result.Probes.HostMemoryMB=[math]::Round($memory[0]/1MB)
    $result.Probes.HostFreeMemoryMB=[math]::Round($memory[1]/1MB)
    $result.Probes.HostLogicalProcessors=[Environment]::ProcessorCount
    $adb=Join-Path $sdk 'platform-tools/adb.exe'
    $version=Invoke-Bounded $adb @('version') -Seconds $CommandTimeoutSeconds
    $result.Probes.AdbVersion=(Get-RunText $version).Trim()
    if($version.TimedOut -or $version.ExitCode -ne 0) { throw 'ADB version sorgusu yanit vermiyor.' }
    $port=5037
    if($env:ANDROID_ADB_SERVER_PORT) { $port=[int]$env:ANDROID_ADB_SERVER_PORT }
    if($env:ADB_SERVER_SOCKET -and $env:ADB_SERVER_SOCKET -notmatch '^tcp:(localhost|127\.0\.0\.1):[0-9]+$') {
        throw 'Yalnizca yerel ADB sunucusu desteklenir.'
    }
    if($env:ADB_SERVER_SOCKET) { $port=[int]($env:ADB_SERVER_SOCKET -split ':')[-1] }
    $socket=New-Object Net.Sockets.TcpClient
    try {
        $connected=$socket.ConnectAsync('127.0.0.1',$port)
        if(-not $connected.Wait(2000) -or -not $socket.Connected) {
            throw 'Yerel ADB sunucusu yok. Android Studio cihaz baglantisini bir kez kurun; betik paylasilan ADB sunucusunu baslatmaz veya oldurmez.'
        }
    } finally { $socket.Dispose() }
    $devices=Invoke-Bounded $adb @('devices') -Seconds $CommandTimeoutSeconds
    if($devices.TimedOut -or $devices.ExitCode -ne 0) { throw 'ADB cihaz listesi yanit vermiyor.' }
    $lines=(Get-RunText $devices) -split "\r?\n"
    $online=@($lines | Where-Object { $_ -match '^\S+\s+device\s*$' } | ForEach-Object { ($_ -split '\s+')[0] })
    if(-not $Serial) {
        if($online.Count -ne 1) { throw 'Tek bir online cihaz yok. -Serial ile test cihazini secin.' }
        $Serial=$online[0]
    }
    if($Serial -notin $online) { throw 'Secilen cihaz online degil (offline/unauthorized olabilir).' }
    $result.Serial=$Serial
    function Probe([string]$Name,[string[]]$ProbeArguments) {
        $run=Invoke-Bounded $adb (@('-s',$Serial)+$ProbeArguments) -Seconds $CommandTimeoutSeconds -LogBase (Join-Path $script:ReportDir $Name)
        if($run.TimedOut -or $run.ExitCode -ne 0) { throw "${Name}: cihaz yanit vermiyor veya komut basarisiz." }
        $text=Get-StdoutText $run; $result.Probes[$Name]=$text; return $text
    }
    if((Probe 'boot' @('shell','getprop','sys.boot_completed')) -ne '1') { throw 'Android acilisi tamamlanmadi.' }
    if((Probe 'shell' @('shell','echo','local-test-ready')) -ne 'local-test-ready') { throw 'ADB shell dogrulanamadi.' }
    [void](Probe 'api' @('shell','getprop','ro.build.version.sdk'))
    [void](Probe 'abi' @('shell','getprop','ro.product.cpu.abi'))
    [void](Probe 'package-manager' @('shell','pm','path','android'))
    [void](Probe 'memory' @('shell','cat','/proc/meminfo'))
    [void](Probe 'display' @('shell','wm','size'))
    [void](Probe 'avd-name' @('shell','getprop','ro.boot.qemu.avd_name'))
    if($result.Probes.api -eq '37') { $result.Warnings+= 'API 37 desteklenir; sorunlu ortamda ayrica API 35 AOSP test AVD onerilir.' }
    $emulator=Join-Path $sdk 'emulator/emulator.exe'
    if(Test-Path $emulator) {
        $v=Invoke-Bounded $emulator @('-version') -Seconds $CommandTimeoutSeconds
        $result.Probes.EmulatorVersion=(Get-RunText $v).Trim()
        $a=Invoke-Bounded $emulator @('-accel-check') -Seconds $CommandTimeoutSeconds
        $result.Probes.Acceleration=(Get-RunText $a).Trim()
        $avds=Invoke-Bounded $emulator @('-list-avds') -Seconds $CommandTimeoutSeconds
        $result.Probes.Avds=(Get-RunText $avds).Trim()
    }
    $result.DeviceReady=$true
} catch { $result.Errors+= $_.Exception.Message }
$result.Ready=$result.HostReady -and ((-not $RequireDevice) -or $result.DeviceReady)
$result | ConvertTo-Json -Depth 8 | Set-Content -Encoding UTF8 (Join-Path $script:ReportDir 'environment.json')
foreach($key in @('JavaVersion','AdbVersion','EmulatorVersion','Acceleration','HostMemoryMB','HostFreeMemoryMB','HostLogicalProcessors','boot','api','abi','display','avd-name')) {
    if($result.Probes.ContainsKey($key)) { Write-Host ("{0}: {1}" -f $key, (($result.Probes[$key] -split "\r?\n" | Select-Object -First 2) -join ' ')) }
}
Write-Host ("HostReady={0}; DeviceReady={1}; Ready={2}" -f $result.HostReady,$result.DeviceReady,$result.Ready)
foreach($errorText in $result.Errors) { Write-Host $errorText }
if($PassThru) { [pscustomobject]$result } elseif(-not $result.Ready) { exit 2 }

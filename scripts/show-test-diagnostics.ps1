# Prints only bounded, redacted failure excerpts from one harness-owned run.
param([Parameter(Mandatory=$true)][ValidatePattern('^\d{8}-\d{6}-(unit|android|lint|all)-[0-9a-f]{6}$')][string]$Run,[string]$Serial)
$root=Join-Path (Split-Path $PSScriptRoot) ('build/local-tests/'+$Run)
foreach($mode in @('Unit','Lint','Android')) {
    foreach($stream in @('stdout','stderr')) {
        $path=Join-Path $root "$mode.$stream.log"
        if(Test-Path $path) {
            Write-Host "$mode / $stream"
            $lines=[IO.File]::ReadAllLines($path)
            $selected=@()
            for($i=0;$i -lt $lines.Length;$i++) {
                if($lines[$i] -match 'What went wrong|^e:|Exception|^> (?!Task )|Error:|error:') {
                    $selected+=$lines[$i]
                    if($i+1 -lt $lines.Length) { $selected+=$lines[$i+1] }
                }
            }
            if($stream -eq 'stdout') { $selected+=@($lines | Select-Object -Last 7) }
            $selected | Select-Object -Unique -First 24 | ForEach-Object {
                Write-Host ($_ -replace '[A-Za-z]:[\\/]Users[\\/][^\s:]+','<LOCAL_PATH>' -replace '(?i)(password|token|secret)=\S+','$1=<REDACTED>')
            }
        }
    }
}
if($Serial) {
    $script:ProjectRoot=Split-Path $PSScriptRoot
    . (Join-Path $PSScriptRoot 'test-common.ps1')
    $script:ReportDir=New-ReportDirectory 'diagnostic'
    $adb=Join-Path (Find-AndroidSdk '') 'platform-tools/adb.exe'
    foreach($query in @(
        @{Name='package'; Arguments=@('shell','pm','path','com.sorumlulukasistani.app.testhost')},
        @{Name='runner'; Arguments=@('shell','pm','list','instrumentation','com.sorumlulukasistani.app.testhost')},
        @{Name='runtime'; Arguments=@('logcat','-d','-t','120','-s','TestRunner:I','AndroidRuntime:E','lmkd:I')}
    )) {
        $r=Invoke-Bounded $adb (@('-s',$Serial)+$query.Arguments) -Seconds 8
        Write-Host ("Device {0}: timeout={1}, exit={2}" -f $query.Name,$r.TimedOut,$r.ExitCode)
        $body=Get-RunText $r
        $body -split "\r?\n" | Select-Object -Last 16 | ForEach-Object { Write-Host $_ }
    }
}

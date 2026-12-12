# Shared Windows PowerShell 5.1 / PowerShell 7 helpers. No machine configuration changes.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
if (-not ('LocalTests.ProcessJob' -as [type])) {
    Add-Type -TypeDefinition @'
using System;
using System.Runtime.InteropServices;
namespace LocalTests {
 public sealed class ProcessJob : IDisposable {
  IntPtr job;
  [DllImport("kernel32.dll", CharSet=CharSet.Unicode)] static extern IntPtr CreateJobObject(IntPtr a,string n);
  [DllImport("kernel32.dll")] static extern bool SetInformationJobObject(IntPtr j,int c,IntPtr p,uint s);
  [DllImport("kernel32.dll")] static extern bool AssignProcessToJobObject(IntPtr j,IntPtr p);
  [DllImport("kernel32.dll")] static extern bool CloseHandle(IntPtr p);
  [StructLayout(LayoutKind.Sequential)] struct Basic { public long a,b; public uint flags; public UIntPtr min,max; public uint limit; public UIntPtr affinity; public uint priority, scheduling; }
  [StructLayout(LayoutKind.Sequential)] struct Io { public ulong a,b,c,d,e,f; }
  [StructLayout(LayoutKind.Sequential)] struct Extended { public Basic basic; public Io io; public UIntPtr processMem,jobMem,peakProcess,peakJob; }
  public ProcessJob() {
   job=CreateJobObject(IntPtr.Zero,null);
   if(job==IntPtr.Zero) throw new System.ComponentModel.Win32Exception();
   Extended e=new Extended(); e.basic.flags=0x2000; // KILL_ON_JOB_CLOSE
   IntPtr p=Marshal.AllocHGlobal(Marshal.SizeOf(e));
   try { Marshal.StructureToPtr(e,p,false); if(!SetInformationJobObject(job,9,p,(uint)Marshal.SizeOf(e))) throw new System.ComponentModel.Win32Exception(); }
   catch { CloseHandle(job); job=IntPtr.Zero; throw; } finally { Marshal.FreeHGlobal(p); }
  }
  public void Assign(IntPtr process) { if(!AssignProcessToJobObject(job,process)) throw new System.ComponentModel.Win32Exception(); }
  [StructLayout(LayoutKind.Sequential)] struct MemoryState { public uint length,load; public ulong total,available,pageTotal,pageAvailable,virtualTotal,virtualAvailable,extended; }
  [DllImport("kernel32.dll", SetLastError=true)] static extern bool GlobalMemoryStatusEx(ref MemoryState state);
  public static ulong[] ReadMemory() {
   MemoryState state=new MemoryState(); state.length=(uint)Marshal.SizeOf(typeof(MemoryState));
   if(!GlobalMemoryStatusEx(ref state)) throw new System.ComponentModel.Win32Exception();
   return new ulong[] { state.total,state.available };
  }
  public void Dispose() { if(job!=IntPtr.Zero) { CloseHandle(job); job=IntPtr.Zero; } }
 }
}
'@
}
function Quote-Local([string]$Value) { return "'" + $Value.Replace("'","''") + "'" }
function Invoke-Bounded {
    param([string]$File,[string[]]$Arguments=@(),[int]$Seconds=20,[string]$Directory=$script:ProjectRoot,
          [string]$LogBase,[hashtable]$Environment=@{})
    if (-not $LogBase) { $LogBase=Join-Path $script:ReportDir ([guid]::NewGuid().ToString('N')) }
    $gateName='Local\SorumlulukTests-'+[guid]::NewGuid().ToString('N')
    $gate=New-Object System.Threading.EventWaitHandle($false,[System.Threading.EventResetMode]::ManualReset,$gateName)
    $command="& "+(Quote-Local $File)+" "+(($Arguments | ForEach-Object { Quote-Local $_ }) -join ' ')
    # This child cannot launch the tool until it has been assigned to our private job.
    $body='$ErrorActionPreference="Stop"; $ProgressPreference="SilentlyContinue"; [Console]::OutputEncoding=New-Object Text.UTF8Encoding($false); $OutputEncoding=[Console]::OutputEncoding; try { $g=[Threading.EventWaitHandle]::OpenExisting('+(Quote-Local $gateName)+'); if(-not $g.WaitOne(10000)){exit 124}; $g.Dispose(); '+$command+'; if($null -ne $LASTEXITCODE){exit $LASTEXITCODE}; exit 0 } catch { [Console]::Error.WriteLine($_.Exception.Message); exit 1 }'
    $encoded=[Convert]::ToBase64String([Text.Encoding]::Unicode.GetBytes($body))
    $psi=New-Object Diagnostics.ProcessStartInfo
    $psi.FileName=Join-Path $PSHOME 'powershell.exe'
    if (-not (Test-Path $psi.FileName)) { $psi.FileName=Join-Path $PSHOME 'pwsh.exe' }
    $psi.Arguments="-NoProfile -NonInteractive -EncodedCommand $encoded"
    $psi.WorkingDirectory=$Directory; $psi.UseShellExecute=$false; $psi.CreateNoWindow=$true
    $psi.RedirectStandardOutput=$true; $psi.RedirectStandardError=$true
    foreach($key in $Environment.Keys) { $psi.EnvironmentVariables[$key]=[string]$Environment[$key] }
    $job=New-Object LocalTests.ProcessJob
    $p=New-Object Diagnostics.Process; $p.StartInfo=$psi
    $out=$null; $err=$null; $copyOut=$null; $copyErr=$null; $started=$false; $assigned=$false; $timedOut=$false; $exitCode=-1
    $watch=[Diagnostics.Stopwatch]::StartNew()
    try {
        $out=[IO.File]::Create("$LogBase.stdout.log"); $err=[IO.File]::Create("$LogBase.stderr.log")
        [void]$p.Start(); $started=$true
        $copyOut=$p.StandardOutput.BaseStream.CopyToAsync($out)
        $copyErr=$p.StandardError.BaseStream.CopyToAsync($err)
        $job.Assign($p.Handle); $assigned=$true
        [void]$gate.Set()
        if(-not $p.WaitForExit($Seconds*1000)) { $timedOut=$true }
        else { $exitCode=$p.ExitCode }
    } finally {
        # Always removes only this invocation's descendants, including a single-use Gradle JVM.
        $job.Dispose()
        if($started -and -not $p.HasExited) { if(-not $assigned) { $p.Kill() }; [void]$p.WaitForExit(5000) }
        if($null -ne $out) { if($null -ne $copyOut) { [void]$copyOut.Wait(5000) }; $out.Dispose() }
        if($null -ne $err) { if($null -ne $copyErr) { [void]$copyErr.Wait(5000) }; $err.Dispose() }
        $gate.Dispose(); $p.Dispose()
    }
    [pscustomobject]@{ ExitCode=$exitCode; TimedOut=$timedOut; Seconds=[math]::Round($watch.Elapsed.TotalSeconds,1)
        OutFile="$LogBase.stdout.log"; ErrFile="$LogBase.stderr.log" }
}
function Get-StdoutText($Run) { [IO.File]::ReadAllText($Run.OutFile).Trim() }
function Get-RunText($Run) { ([IO.File]::ReadAllText($Run.OutFile)+"`n"+[IO.File]::ReadAllText($Run.ErrFile)) }
function New-ReportDirectory([string]$Kind) {
    $base=Join-Path $script:ProjectRoot 'build/local-tests'
    [void][IO.Directory]::CreateDirectory($base)
    $dir=Join-Path $base ((Get-Date -Format 'yyyyMMdd-HHmmss')+'-'+$Kind+'-'+[guid]::NewGuid().ToString('N').Substring(0,6))
    [void][IO.Directory]::CreateDirectory($dir)
    return $dir
}
function Find-AndroidSdk([string]$Explicit) {
    if($Explicit -and -not (Test-Path (Join-Path $Explicit 'platform-tools/adb.exe'))) { throw 'Belirtilen SdkRoot gecersiz.' }
    foreach($path in @($Explicit,$env:ANDROID_SDK_ROOT,$env:ANDROID_HOME,(Join-Path $env:LOCALAPPDATA 'Android/Sdk'))) {
        if($path -and (Test-Path (Join-Path $path 'platform-tools/adb.exe'))) { return [IO.Path]::GetFullPath($path) }
    }
    $cmd=Get-Command adb.exe -ErrorAction SilentlyContinue
    if($cmd) { return Split-Path (Split-Path $cmd.Source) }
    throw 'Android SDK bulunamadi. -SdkRoot veya ANDROID_SDK_ROOT belirtin; local.properties okunmaz.'
}
function Find-JavaHome([string]$Explicit) {
    if($Explicit -and -not (Test-Path (Join-Path $Explicit 'bin/java.exe'))) { throw 'Belirtilen JavaHome gecersiz.' }
    foreach($path in @($Explicit,$env:JAVA_HOME,(Join-Path $env:ProgramFiles 'Android/Android Studio/jbr'))) {
        if($path -and (Test-Path (Join-Path $path 'bin/java.exe'))) { return [IO.Path]::GetFullPath($path) }
    }
    $cmd=Get-Command java.exe -ErrorAction SilentlyContinue
    if($cmd) { return Split-Path (Split-Path $cmd.Source) }
    throw 'JDK bulunamadi. -JavaHome veya JAVA_HOME belirtin.'
}
function Read-SafeXml([string]$Path) {
    $settings=New-Object Xml.XmlReaderSettings
    $settings.DtdProcessing=[Xml.DtdProcessing]::Prohibit; $settings.XmlResolver=$null
    $reader=[Xml.XmlReader]::Create($Path,$settings)
    try { $doc=New-Object Xml.XmlDocument; $doc.XmlResolver=$null; $doc.Load($reader); return ,$doc }
    finally { $reader.Dispose() }
}
function Read-TestResults([string[]]$Paths) {
    $passed=0; $failed=0; $skipped=0; $errors=@(); $names=@{}
    foreach($path in $Paths) {
        $doc=Read-SafeXml $path
        foreach($case in $doc.SelectNodes('//testcase')) {
            $key=$case.GetAttribute('classname')+'#'+$case.GetAttribute('name')
            if($names.ContainsKey($key)) { throw "Mukerrer test raporu: $key" }; $names[$key]=$true
            $fail=$case.SelectSingleNode('failure|error')
            if($fail) { $failed++; $errors+= [pscustomobject]@{ Name=$key; Reason=$fail.GetAttribute('message'); Type=$fail.GetAttribute('type') } }
            elseif($case.SelectSingleNode('skipped')) { $skipped++ }
            else { $passed++ }
        }
        if($doc.SelectNodes('//testsuite/failure|//testsuite/error').Count -gt 0) { throw 'Test suite altyapi hatasi iceriyor.' }
    }
    [pscustomobject]@{ Passed=$passed; Failed=$failed; Skipped=$skipped; Total=$passed+$failed+$skipped; Failures=@($errors) }
}

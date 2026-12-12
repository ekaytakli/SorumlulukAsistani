# Offline self-tests for the harness: no Android device and no Gradle execution.
$script:ProjectRoot=Split-Path $PSScriptRoot
. (Join-Path $PSScriptRoot 'test-common.ps1')
$script:ReportDir=New-ReportDirectory 'self-test'
function Assert-Local([bool]$Value,[string]$Message) { if(-not $Value) { throw $Message } }
$memory=[LocalTests.ProcessJob]::ReadMemory()
Assert-Local ($memory[0] -gt 0 -and $memory[1] -le $memory[0]) 'Native memory probe failed.'
$testShell=Join-Path $PSHOME 'powershell.exe'
if(-not (Test-Path $testShell)) { $testShell=Join-Path $PSHOME 'pwsh.exe' }
$files=Get-ChildItem $PSScriptRoot -Filter '*.ps1' -File
foreach($file in $files) {
    $tokens=$null; $errors=$null
    [void][Management.Automation.Language.Parser]::ParseFile($file.FullName,[ref]$tokens,[ref]$errors)
    Assert-Local ($errors.Count -eq 0) ("PowerShell syntax: "+($errors | Out-String))
}
$r=Invoke-Bounded $testShell @('-NoProfile','-Command','exit 0') -Seconds 10
Assert-Local (-not $r.TimedOut -and $r.ExitCode -eq 0) 'Success exit handling failed.'
$r=Invoke-Bounded $testShell @('-NoProfile','-Command','exit 7') -Seconds 10
Assert-Local ($r.ExitCode -eq 7) 'Nonzero exit handling failed.'
$pidFile=Join-Path $script:ReportDir 'child.pid'
$worker=Join-Path $script:ReportDir 'sleep-worker.ps1'
# Generated synthetic worker and fixtures stay under ignored build/, never source edits.
$workerText='$p=Start-Process -FilePath '+(Quote-Local $testShell)+' -ArgumentList "-NoProfile -Command Start-Sleep -Seconds 60" -PassThru; $p.Id | Set-Content '+(Quote-Local $pidFile)+'; Start-Sleep -Seconds 60'
[IO.File]::WriteAllText($worker,$workerText)
$r=Invoke-Bounded $testShell @('-NoProfile','-File',$worker) -Seconds 3
Assert-Local $r.TimedOut 'Timeout was not detected.'
Assert-Local (Test-Path $pidFile) 'Child process fixture did not start.'
$childId=[int]([IO.File]::ReadAllText($pidFile).Trim())
Assert-Local ($null -eq (Get-Process -Id $childId -ErrorAction SilentlyContinue)) 'Owned descendant survived job disposal.'
$stdoutFixture=Join-Path $script:ReportDir 'probe.stdout.log'
$stderrFixture=Join-Path $script:ReportDir 'probe.stderr.log'
[IO.File]::WriteAllText($stdoutFixture,"1"+[Environment]::NewLine)
[IO.File]::WriteAllText($stderrFixture,'#< CLIXML synthetic progress')
$probe=[pscustomobject]@{ OutFile=$stdoutFixture; ErrFile=$stderrFixture }
Assert-Local ((Get-StdoutText $probe) -eq '1') 'Successful probe was polluted by stderr.'
$xml=Join-Path $script:ReportDir 'TEST-fixture.xml'
[IO.File]::WriteAllText($xml,'<testsuites><testsuite><testcase classname="Synthetic" name="pass"/><testcase classname="Synthetic" name="fail"><failure type="java.lang.AssertionError" message="synthetic expected mismatch"/></testcase><testcase classname="Synthetic" name="skip"><skipped/></testcase></testsuite></testsuites>')
$counts=Read-TestResults @($xml)
Assert-Local ($counts.Passed -eq 1 -and $counts.Failed -eq 1 -and $counts.Skipped -eq 1 -and $counts.Total -eq 3) 'JUnit counts failed.'
Assert-Local ($counts.Failures[0].Name -eq 'Synthetic#fail') 'Failure name missing.'
[IO.File]::WriteAllText($xml,'<!DOCTYPE x [<!ENTITY leak SYSTEM "file:///never-read">]><testsuite/>')
$rejected=$false
try { [void](Read-TestResults @($xml)) } catch { $rejected=$true }
Assert-Local $rejected 'DTD input was accepted.'
Write-Host 'PASS: syntax, success, nonzero, timeout, owned-child cleanup, JUnit counts/names, DTD rejection.'

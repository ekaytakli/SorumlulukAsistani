[CmdletBinding()]
param(
    [ValidateSet('Unit','Android','Lint','All')][string]$Mode='Unit',
    [string]$SdkRoot,[string]$JavaHome,[string]$Serial,
    [ValidateRange(15,3600)][int]$UnitTimeoutSeconds=300,
    [ValidateRange(15,3600)][int]$AndroidTimeoutSeconds=300,
    [ValidateRange(15,3600)][int]$LintTimeoutSeconds=300,
    [ValidateRange(3,60)][int]$CommandTimeoutSeconds=10,
    [switch]$Force
)
$script:ProjectRoot=Split-Path $PSScriptRoot
. (Join-Path $PSScriptRoot 'test-common.ps1')
$script:ReportDir=New-ReportDirectory $Mode.ToLowerInvariant()
$reportDir=$script:ReportDir
$summary=[ordered]@{ Mode=$Mode; Outcome='Infrastructure'; StartedUtc=[DateTime]::UtcNow.ToString('o'); Steps=@(); Errors=@(); Complete=$false }
$lock=$null; $exitStatus=2
try {
    $lock=[IO.File]::Open((Join-Path $script:ProjectRoot 'build/local-tests/run.lock'),[IO.FileMode]::OpenOrCreate,[IO.FileAccess]::ReadWrite,[IO.FileShare]::None)
    $modes=if($Mode -eq 'All') { @('Unit','Lint','Android') } else { @($Mode) }
    # Gradle tracks all declared task inputs, resources and toolchain changes; no secondary source cache.
    foreach($kind in $modes) {
        Write-Host "Kontrol: $kind"
        $needsDevice=$kind -eq 'Android'
        $envResult=& (Join-Path $PSScriptRoot 'check-test-environment.ps1') -SdkRoot $SdkRoot -JavaHome $JavaHome -Serial $Serial -CommandTimeoutSeconds $CommandTimeoutSeconds -RequireDevice:$needsDevice -HostOnly:(-not $needsDevice) -PassThru
        # Dot-sourced helpers in a child script have their own script scope. Keep our run directory.
        $script:ReportDir=$reportDir
        if(-not $envResult.Ready) {
            $summary.Steps+= [pscustomobject]@{ Mode=$kind; Outcome='Environment'; Complete=$false; Counts=$null; Errors=@($envResult.Errors) }
            $summary.Errors+= "$kind ortam kontrolu basarisiz."
            continue
        }
        $task=switch($kind) { 'Unit' { ':app:testDebugUnitTest' }; 'Lint' { ':app:lintDebug' }; 'Android' { ':app:connectedUitestAndroidTest' } }
        $seconds=switch($kind) { 'Unit' {$UnitTimeoutSeconds}; 'Lint' {$LintTimeoutSeconds}; 'Android' {$AndroidTimeoutSeconds} }
        $arguments=@($task,'--console=plain','--no-daemon','--max-workers=2')
        if($Force) { $arguments+='--rerun-tasks' }
        if($kind -eq 'Android') { $arguments+=@('-PisolatedTests=true','-Pandroid.testInstrumentationRunnerArguments.isolatedTests=true') }
        $start=[DateTime]::UtcNow
        $run=Invoke-Bounded (Join-Path $script:ProjectRoot 'gradlew.bat') $arguments -Seconds $seconds -LogBase (Join-Path $reportDir $kind) -Environment @{
            JAVA_HOME=$envResult.JavaHome; ANDROID_HOME=$envResult.SdkRoot; ANDROID_SDK_ROOT=$envResult.SdkRoot
            ANDROID_SERIAL=if($needsDevice) {$envResult.Serial} else {''}
        }
        if($kind -eq 'Android' -and ($run.TimedOut -or $run.ExitCode -ne 0)) {
            foreach($package in @('com.sorumlulukasistani.app.testhost','com.sorumlulukasistani.app.testhost.test')) {
                [void](Invoke-Bounded (Join-Path $envResult.SdkRoot 'platform-tools/adb.exe') @('-s',$envResult.Serial,'shell','am','force-stop',$package) -Seconds $CommandTimeoutSeconds)
            }
        }
        $text=Get-RunText $run
        $step=[ordered]@{ Mode=$kind; Outcome='Infrastructure'; Complete=$false; Reused=$false; ExitCode=$run.ExitCode; TimedOut=$run.TimedOut; Seconds=$run.Seconds; Counts=$null; Issues=@() }
        $upToDate=$text -match ([regex]::Escape($task)+' UP-TO-DATE')
        if($run.TimedOut) { $step.Outcome='Timeout' }
        try {
            if($kind -eq 'Lint') {
                $path=Join-Path $script:ProjectRoot 'app/build/reports/lint-results-debug.xml'
                if((Test-Path $path) -and ($upToDate -or (Get-Item $path).LastWriteTimeUtc -ge $start)) {
                    $doc=Read-SafeXml $path
                    $step.Issues=@($doc.SelectNodes('//issue') | ForEach-Object { [pscustomobject]@{ Id=$_.GetAttribute('id'); Severity=$_.GetAttribute('severity'); Message=$_.GetAttribute('message') } })
                    if(-not $run.TimedOut) {
                        $step.Complete=$true
                        if($run.ExitCode -eq 0) {$step.Outcome='Passed'} else {$step.Outcome='AnalysisFailure'}
                    }
                }
            } else {
                $relative=if($kind -eq 'Unit') { 'app/build/test-results/testDebugUnitTest' } else { 'app/build/outputs/androidTest-results/connected/uitest' }
                $root=Join-Path $script:ProjectRoot $relative
                $files=@()
                if(Test-Path $root) {
                    $files=@(Get-ChildItem $root -Recurse -Filter 'TEST-*.xml' -File | Where-Object {
                        $upToDate -or $_.LastWriteTimeUtc -ge $start
                    })
                }
                if($files.Count -gt 0) {
                    $step.Counts=Read-TestResults @($files.FullName)
                    # Copy generated results into this ignored run directory; never reuse stale XML silently.
                    $n=0
                    foreach($file in $files) { $n++; Copy-Item $file.FullName (Join-Path $reportDir "$kind-results-$n.xml") }
                    if(-not $run.TimedOut -and $step.Counts.Total -gt 0) {
                        if($step.Counts.Failed -gt 0) {
                            $step.Outcome='TestFailure'
                            $step.Complete=($text -notmatch 'DeviceException|Test run failed|INSTRUMENTATION_FAILED|Process crashed')
                            $step['FailureKind']=if(@($step.Counts.Failures | Where-Object { $_.Type -notmatch 'Assertion|ComparisonFailure' }).Count -eq 0) {'Assertion'} else {'Execution'}
                        }
                        elseif($run.ExitCode -eq 0) { $step.Outcome='Passed'; $step.Complete=$true }
                    }
                }
            }
        } catch { $summary.Errors+= "$kind raporu okunamadi: $($_.Exception.Message)" }
        if($upToDate -and $step.Complete) { $step.Reused=$true }
        if(-not $step.Complete -and $step.Outcome -eq 'TestFailure') { $step.Outcome='Infrastructure' }
        $summary.Steps+=[pscustomobject]$step
        Write-Host ("{0}: {1}, exit={2}, sure={3}s" -f $kind,$step.Outcome,$step.ExitCode,$step.Seconds)
        if($null -ne $step.Counts) {
            Write-Host ("Basarili={0}, Basarisiz={1}, Atlanan={2}, Toplam={3}; Kesin={4}" -f $step.Counts.Passed,$step.Counts.Failed,$step.Counts.Skipped,$step.Counts.Total,$step.Complete)
            foreach($failure in $step.Counts.Failures) { Write-Host ("BASARISIZ: "+$failure.Name+" - "+$failure.Reason) }
        } elseif($kind -ne 'Lint') { Write-Host 'Dogrulanmis test sayisi yok; testler basarili kabul edilmedi.' }
    }
    if(@($summary.Steps | Where-Object { $_.Outcome -ne 'Passed' }).Count -eq 0) { $summary.Outcome='Passed';$summary.Complete=$true;$exitStatus=0 }
    elseif(@($summary.Steps | Where-Object { $_.Outcome -in 'TestFailure','AnalysisFailure' }).Count -gt 0) { $summary.Outcome='TestOrAnalysisFailure';$exitStatus=1 }
} catch { $summary.Errors+= $_.Exception.Message }
finally {
    if($lock) { $lock.Dispose() }
    $summary | ConvertTo-Json -Depth 16 | Set-Content -Encoding UTF8 (Join-Path $reportDir 'summary.json')
}
Write-Host ("Sonuc: "+$summary.Outcome+"; rapor: build/local-tests/"+(Split-Path $reportDir -Leaf)+"/summary.json")
foreach($message in $summary.Errors) { Write-Host $message }
if($exitStatus -ne 0) {
    & (Join-Path $PSScriptRoot 'show-test-diagnostics.ps1') -Run (Split-Path $reportDir -Leaf)
}
exit $exitStatus

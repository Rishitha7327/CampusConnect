$ErrorActionPreference = 'Stop'

Import-Module (Join-Path $PSScriptRoot '..\smtp-diagnostics.psm1') -Force

function Assert-Equal {
    param(
        [Parameter(Mandatory = $true)]$Actual,
        [Parameter(Mandatory = $true)]$Expected,
        [Parameter(Mandatory = $true)][string]$Message
    )
    if ($Actual -ne $Expected) {
        throw $Message
    }
}

$testDirectory = Join-Path ([System.IO.Path]::GetTempPath()) `
    ('campusconnect-smtp-diagnostics-' + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $testDirectory | Out-Null

try {
    $restrictedDirectory = Join-Path $testDirectory 'restricted'
    New-Item -ItemType Directory -Path $restrictedDirectory | Out-Null
    $preExistingFile = Join-Path $restrictedDirectory 'pre-existing.log'
    [System.IO.File]::WriteAllText($preExistingFile, 'Synthetic pre-existing diagnostic')
    Initialize-SmtpDiagnosticDirectory -Path $restrictedDirectory
    $diagnosticFile = New-SmtpDiagnosticFile `
        -Directory $restrictedDirectory `
        -Name 'synthetic-maven.log'
    Save-SmtpMavenOutput `
        -Path $diagnosticFile `
        -Stdout 'Synthetic stdout secret marker' `
        -Stderr 'Synthetic stderr detail'
    $storedOutput = [System.IO.File]::ReadAllText($diagnosticFile)
    if (-not $storedOutput.Contains('===== MAVEN STDOUT =====') -or
            -not $storedOutput.Contains('===== MAVEN STDERR =====') -or
            -not $storedOutput.Contains('Synthetic stdout secret marker')) {
        throw 'Maven diagnostic stream preservation failed.'
    }

    $currentUserSid = [System.Security.Principal.WindowsIdentity]::GetCurrent().User.Value
    $directoryAcl = Get-Acl -LiteralPath $restrictedDirectory
    $fileAcl = Get-Acl -LiteralPath $diagnosticFile
    $preExistingAcl = Get-Acl -LiteralPath $preExistingFile
    if (-not $directoryAcl.AreAccessRulesProtected -or
            -not $fileAcl.AreAccessRulesProtected -or
            -not $preExistingAcl.AreAccessRulesProtected) {
        throw 'Diagnostic ACL inheritance was not disabled.'
    }
    foreach ($acl in @($directoryAcl, $fileAcl, $preExistingAcl)) {
        $allowedSids = @(
            $acl.GetAccessRules($true, $true, [System.Security.Principal.SecurityIdentifier]) |
                Where-Object { $_.AccessControlType -eq 'Allow' } |
                ForEach-Object { $_.IdentityReference.Value }
        )
        if ($allowedSids.Count -ne 1 -or $allowedSids[0] -ne $currentUserSid) {
            throw 'Diagnostic ACL does not restrict access to the current user.'
        }
    }

    $sourceReports = Join-Path $testDirectory 'source-reports'
    $archiveDirectory = Join-Path $restrictedDirectory 'archive'
    New-Item -ItemType Directory -Path $sourceReports | Out-Null
    Initialize-SmtpDiagnosticDirectory -Path $archiveDirectory
    [System.IO.File]::WriteAllText(
        (Join-Path $sourceReports 'TEST-com.campusconnect.notification.email.SmtpProviderSmokeTestIT.xml'),
        '<testsuite tests="1" failures="0" errors="0" skipped="0" />')
    [System.IO.File]::WriteAllText(
        (Join-Path $sourceReports 'failsafe-summary.xml'),
        '<failsafe-summary result="0" />')
    $archiveResult = Copy-SmtpFailsafeReports `
        -SourceDirectory $sourceReports `
        -DestinationDirectory $archiveDirectory `
        -Prefix 'synthetic'
    Assert-Equal $archiveResult.Paths.Count 2 'Expected both Failsafe report files to be archived.'
    Assert-Equal $archiveResult.FailedReportNames.Count 0 'Unexpected Failsafe archive failures.'
    if (($archiveResult.Paths -join '|') -notmatch 'TEST-com\.campusconnect\.notification\.email\.SmtpProviderSmokeTestIT\.xml' -or
            ($archiveResult.Paths -join '|') -notmatch 'failsafe-summary\.xml') {
        throw 'Expected both the SMTP test XML and Failsafe summary to be archived.'
    }
    foreach ($archivedReport in $archiveResult.Paths) {
        if (-not (Get-Acl -LiteralPath $archivedReport).AreAccessRulesProtected) {
            throw 'Archived Failsafe report ACL was not protected.'
        }
    }

    $reportPath = Join-Path $testDirectory 'synthetic-failsafe-report.xml'
    $syntheticXml = @'
<testsuite tests="2" failures="1" errors="0" skipped="0">
  <testcase name="smtpFailure">
    <failure type="org.example.SmtpConnectException" message="Synthetic credential marker must not appear in summary">Synthetic private stack detail</failure>
  </testcase>
</testsuite>
'@
    [System.IO.File]::WriteAllText($reportPath, $syntheticXml)

    $summary = Get-SmtpFailureSummary `
        -Stdout '' `
        -Stderr 'Synthetic password marker must not appear in summary' `
        -FailsafeReportPath $reportPath
    Assert-Equal $summary.Stage 'Failsafe test execution' 'Expected Failsafe test stage.'
    Assert-Equal $summary.Result 'failed' 'Expected synthetic failure result.'
    Assert-Equal $summary.Tests 2 'Expected synthetic test count.'
    Assert-Equal $summary.Failures 1 'Expected synthetic failure count.'
    Assert-Equal $summary.ExceptionClasses[0] 'org.example.SmtpConnectException' `
        'Expected safe exception class extraction.'
    $summaryText = ConvertTo-Json -InputObject $summary -Compress
    if ($summaryText -match 'Synthetic credential marker|Synthetic password marker|Synthetic private stack detail') {
        throw 'Safe summary included synthetic secret or stack content.'
    }
    $staleSummary = Get-SmtpFailureSummary `
        -Stdout '' `
        -Stderr '' `
        -FailsafeReportPath $reportPath `
        -BaselineReportHash (Get-FileHash -LiteralPath $reportPath -Algorithm SHA256).Hash `
        -BaselineReportLastWriteTimeUtc (Get-Item -LiteralPath $reportPath).LastWriteTimeUtc
    Assert-Equal $staleSummary.HasFreshReport $false `
        'An unchanged pre-run Failsafe report was treated as current-run output.'

    $passingReportPath = Join-Path $testDirectory 'synthetic-passing-report.xml'
    $priorReportXml = '<testsuite tests="1" failures="0" errors="0" skipped="1" />'
    $passingReportXml = '<testsuite tests="1" failures="0" errors="0" skipped="0" />'
    [System.IO.File]::WriteAllText($passingReportPath, $priorReportXml)
    $priorReportHash = (Get-FileHash -LiteralPath $passingReportPath -Algorithm SHA256).Hash
    $priorReportLastWriteTimeUtc = (Get-Item -LiteralPath $passingReportPath).LastWriteTimeUtc
    [System.IO.File]::WriteAllText($passingReportPath, $passingReportXml)
    [System.IO.File]::SetLastWriteTimeUtc(
        $passingReportPath,
        $priorReportLastWriteTimeUtc.AddSeconds(2))
    $passingSummary = Get-SmtpFailureSummary `
        -Stdout '' `
        -Stderr '' `
        -FailsafeReportPath $passingReportPath `
        -BaselineReportHash $priorReportHash `
        -BaselineReportLastWriteTimeUtc $priorReportLastWriteTimeUtc
    Assert-Equal $passingSummary.HasFreshReport $true `
        'A changed current-run passing report was not detected as fresh.'
    Assert-Equal $passingSummary.Result 'passed' `
        'A fresh report with zero failures and errors was not reported as passed.'
    Assert-Equal $passingSummary.Tests 1 'Expected current-run passing test count.'
    Assert-Equal $passingSummary.Failures 0 'Expected no failures in passing report.'
    Assert-Equal $passingSummary.Errors 0 'Expected no errors in passing report.'
    Assert-Equal $passingSummary.Skipped 0 'Expected no skipped tests in passing report.'

    $preRunArchivedReportPath = Join-Path $testDirectory 'before-run-TEST-smtp.xml'
    [System.IO.File]::WriteAllText($preRunArchivedReportPath, $priorReportXml)
    $missingSummary = Get-SmtpFailureSummary `
        -Stdout '' `
        -Stderr '' `
        -FailsafeReportPath (Join-Path $testDirectory 'missing-report.xml') `
        -BaselineReportHash $priorReportHash `
        -BaselineReportLastWriteTimeUtc $priorReportLastWriteTimeUtc
    Assert-Equal $missingSummary.HasFreshReport $false `
        'An archived pre-run report was incorrectly treated as current-run output.'
    Assert-Equal $missingSummary.Result 'unknown' `
        'A missing Failsafe report was incorrectly assigned a test result.'
    Assert-Equal $missingSummary.Tests 0 'A missing report must not report test counts.'

    $buildSummary = Get-SmtpFailureSummary `
        -Stdout '[ERROR] Failed to execute goal org.apache.maven.plugins:maven-compiler-plugin:3.15.0:compile (default-compile) on project campusconnect-backend' `
        -Stderr '' `
        -FailsafeReportPath (Join-Path $testDirectory 'missing-report.xml')
    Assert-Equal $buildSummary.Stage 'Maven maven-compiler-plugin:compile' `
        'Expected Maven compilation stage extraction.'

    $powershellPath = [System.Diagnostics.Process]::GetCurrentProcess().MainModule.FileName
    $exitProcessInfo = New-Object System.Diagnostics.ProcessStartInfo
    $exitProcessInfo.FileName = $powershellPath
    $exitProcessInfo.Arguments = '-NoProfile -NonInteractive -EncodedCommand ' +
        [Convert]::ToBase64String([System.Text.Encoding]::Unicode.GetBytes('exit 37'))
    $exitProcessInfo.UseShellExecute = $false
    $exitProcessInfo.CreateNoWindow = $true
    $exitProcess = New-Object System.Diagnostics.Process
    $exitProcess.StartInfo = $exitProcessInfo
    $faultedTaskSource = [System.Threading.Tasks.TaskCompletionSource[string]]::new()
    $faultedTaskSource.SetException([InvalidOperationException]::new('Synthetic private output failure'))
    $completedTaskSource = [System.Threading.Tasks.TaskCompletionSource[string]]::new()
    $completedTaskSource.SetResult('Synthetic stderr')
    try {
        if (-not $exitProcess.Start()) {
            throw 'Could not start synthetic exit-code process.'
        }
        $exitCapture = Get-SmtpProcessOutput `
            -Process $exitProcess `
            -StdoutTask $faultedTaskSource.Task `
            -StderrTask $completedTaskSource.Task
        Assert-Equal $exitCapture.ExitCode 37 `
            'Output collection failure changed the child process exit code.'
        Assert-Equal $exitCapture.CollectionExceptionClasses[0] 'System.InvalidOperationException' `
            'Expected safe output collection exception type.'
    } finally {
        if (-not $exitProcess.HasExited) {
            $exitProcess.Kill()
            $exitProcess.WaitForExit()
        }
        $exitProcess.Dispose()
    }

    $treeGateName = 'Local\CampusConnect-Smtp-Diagnostic-Test-' + [Guid]::NewGuid().ToString('N')
    $treeGate = [System.Threading.EventWaitHandle]::new(
        $false,
        [System.Threading.EventResetMode]::ManualReset,
        $treeGateName)
    $childPidPath = Join-Path $testDirectory 'synthetic-child.pid'
    $childScriptPath = Join-Path $testDirectory 'synthetic-child.ps1'
    $parentScriptPath = Join-Path $testDirectory 'synthetic-parent.ps1'
    [System.IO.File]::WriteAllText($childScriptPath, 'Start-Sleep -Seconds 60')
    $parentScript = @'
$gate = [System.Threading.EventWaitHandle]::OpenExisting($env:TEST_START_GATE)
try {
    $gate.WaitOne() | Out-Null
} finally {
    $gate.Dispose()
}
$childArguments = '-NoProfile -NonInteractive -File "' + $env:TEST_CHILD_FILE + '"'
$child = Start-Process -FilePath $env:TEST_POWERSHELL `
    -ArgumentList $childArguments `
    -PassThru
[System.IO.File]::WriteAllText($env:TEST_CHILD_PID_FILE, [string]$child.Id)
$child.WaitForExit()
'@
    [System.IO.File]::WriteAllText($parentScriptPath, $parentScript)
    $treeProcessInfo = New-Object System.Diagnostics.ProcessStartInfo
    $treeProcessInfo.FileName = $powershellPath
    $treeProcessInfo.Arguments = '-NoProfile -NonInteractive -File "' + $parentScriptPath + '"'
    $treeProcessInfo.UseShellExecute = $false
    $treeProcessInfo.CreateNoWindow = $true
    $treeProcessInfo.RedirectStandardOutput = $true
    $treeProcessInfo.RedirectStandardError = $true
    $treeProcessInfo.EnvironmentVariables['TEST_START_GATE'] = $treeGateName
    $treeProcessInfo.EnvironmentVariables['TEST_POWERSHELL'] = $powershellPath
    $treeProcessInfo.EnvironmentVariables['TEST_CHILD_FILE'] = $childScriptPath
    $treeProcessInfo.EnvironmentVariables['TEST_CHILD_PID_FILE'] = $childPidPath
    $treeProcess = New-Object System.Diagnostics.Process
    $treeProcess.StartInfo = $treeProcessInfo
    $treeJob = $null
    $treeProcessStarted = $false
    $childProcessId = 0
    try {
        $treeJob = New-SmtpProcessJob
        if (-not $treeProcess.Start()) {
            throw 'Could not start synthetic process-tree parent.'
        }
        $treeProcessStarted = $true
        $treeJob.Assign($treeProcess)
        $treeGate.Set() | Out-Null
        $treeStdout = $treeProcess.StandardOutput.ReadToEndAsync()
        $treeStderr = $treeProcess.StandardError.ReadToEndAsync()
        $deadline = [DateTime]::UtcNow.AddSeconds(10)
        while (-not (Test-Path -LiteralPath $childPidPath -PathType Leaf) -and
                [DateTime]::UtcNow -lt $deadline) {
            Start-Sleep -Milliseconds 50
        }
        if (-not (Test-Path -LiteralPath $childPidPath -PathType Leaf)) {
            throw 'Synthetic descendant process did not start.'
        }
        $childProcessId = [int][System.IO.File]::ReadAllText($childPidPath)
        if ($null -eq (Get-Process -Id $childProcessId -ErrorAction SilentlyContinue)) {
            throw 'Synthetic descendant process exited before tree termination.'
        }

        $treeJob.Terminate(37)
        if (-not $treeProcess.WaitForExit(5000)) {
            throw 'Synthetic parent remained alive after job termination.'
        }
        if ($null -ne (Get-Process -Id $childProcessId -ErrorAction SilentlyContinue)) {
            throw 'Synthetic descendant remained alive after job termination.'
        }
        $treeStdout.Wait()
        $treeStderr.Wait()
    } finally {
        if ($null -ne $treeJob) {
            $treeJob.Dispose()
        }
        if ($treeProcessStarted -and -not $treeProcess.HasExited) {
            $treeProcess.Kill()
            $treeProcess.WaitForExit()
        }
        $treeGate.Dispose()
        $treeProcess.Dispose()
    }

    Write-Output 'Synthetic SMTP diagnostic extraction tests passed.'
} finally {
    Remove-Item -LiteralPath $testDirectory -Recurse -Force
}

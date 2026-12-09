[CmdletBinding()]
param(
    [switch]$AuthorizeSending
)

$ErrorActionPreference = 'Stop'
# This runner intentionally supports Brevo only; alternative relays need a separate reviewed path.
$expectedSmtpHost = 'smtp-relay.brevo.com'

if (-not $AuthorizeSending) {
    throw 'Sending is disabled. Re-run with -AuthorizeSending only when ready to send one test email.'
}

$backendDirectory = Split-Path -Parent $PSScriptRoot
$environmentFile = Join-Path $backendDirectory '.env'
Import-Module (Join-Path $PSScriptRoot 'smtp-diagnostics.psm1') -Force
if (-not (Test-Path -LiteralPath $environmentFile -PathType Leaf)) {
    throw 'The backend .env file was not found.'
}

function Read-LocalEnvironmentFile {
    param([Parameter(Mandatory = $true)][string]$Path)

    $values = @{}
    $lineNumber = 0
    foreach ($line in [System.IO.File]::ReadAllLines($Path)) {
        $lineNumber++
        $trimmedLine = $line.Trim()
        if ([string]::IsNullOrWhiteSpace($trimmedLine) -or $trimmedLine.StartsWith('#')) {
            continue
        }

        $separator = $line.IndexOf('=')
        if ($separator -lt 1) {
            throw ".env contains an invalid entry at line $lineNumber."
        }
        $key = $line.Substring(0, $separator).Trim()
        if ($key -notmatch '^[A-Za-z_][A-Za-z0-9_]*$') {
            throw ".env contains an invalid key at line $lineNumber."
        }
        if ($values.ContainsKey($key)) {
            throw ".env contains a duplicate key at line $lineNumber."
        }

        $value = $line.Substring($separator + 1).Trim()
        if ($value.Length -ge 2) {
            $firstCharacter = $value[0]
            $lastCharacter = $value[$value.Length - 1]
            if (($firstCharacter -eq '"' -and $lastCharacter -eq '"') -or
                    ($firstCharacter -eq "'" -and $lastCharacter -eq "'")) {
                $value = $value.Substring(1, $value.Length - 2)
            }
        }
        $values.Add($key, $value)
    }
    return ,$values
}

function Get-Setting {
    param(
        [Parameter(Mandatory = $true)][string]$Name,
        [string]$DefaultValue
    )
    if ($environmentValues.ContainsKey($Name) -and
            -not [string]::IsNullOrWhiteSpace([string]$environmentValues[$Name])) {
        return [string]$environmentValues[$Name]
    }
    if ($PSBoundParameters.ContainsKey('DefaultValue')) {
        return $DefaultValue
    }
    throw "Required SMTP smoke-test setting is missing: $Name"
}

function Get-BooleanSetting {
    param(
        [Parameter(Mandatory = $true)][string]$Name,
        [Parameter(Mandatory = $true)][bool]$DefaultValue
    )
    $value = Get-Setting -Name $Name -DefaultValue $DefaultValue.ToString().ToLowerInvariant()
    $parsed = $false
    if (-not [bool]::TryParse($value, [ref]$parsed)) {
        throw "SMTP setting must be true or false: $Name"
    }
    return $parsed
}

function Assert-PositiveInteger {
    param([Parameter(Mandatory = $true)][string]$Name)
    $value = Get-Setting -Name $Name -DefaultValue '5000'
    $parsed = 0
    if (-not [int]::TryParse($value, [ref]$parsed) -or $parsed -lt 1) {
        throw "SMTP timeout must be a positive integer: $Name"
    }
}

$environmentValues = Read-LocalEnvironmentFile -Path $environmentFile

$hostName = Get-Setting -Name 'SPRING_MAIL_HOST'
$portText = Get-Setting -Name 'SPRING_MAIL_PORT'
$recipient = Get-Setting -Name 'CAMPUSCONNECT_SMTP_TEST_RECIPIENT'
$sender = Get-Setting -Name 'CAMPUSCONNECT_EMAIL_FROM'
$frontendUrl = Get-Setting -Name 'CAMPUSCONNECT_FRONTEND_BASE_URL'
$authenticationEnabled = Get-BooleanSetting -Name 'CAMPUSCONNECT_SMTP_AUTH_ENABLED' -DefaultValue $true
$startTlsEnabled = Get-BooleanSetting -Name 'CAMPUSCONNECT_SMTP_STARTTLS_ENABLED' -DefaultValue $true
$startTlsRequired = Get-BooleanSetting -Name 'CAMPUSCONNECT_SMTP_STARTTLS_REQUIRED' -DefaultValue $true
$sslEnabled = Get-BooleanSetting -Name 'CAMPUSCONNECT_SMTP_SSL_ENABLED' -DefaultValue $false

$port = 0
if (-not [string]::Equals(
        $hostName,
        $expectedSmtpHost,
        [System.StringComparison]::OrdinalIgnoreCase)) {
    throw 'SPRING_MAIL_HOST must be smtp-relay.brevo.com; alternative SMTP providers are not supported by this smoke-test runner.'
}
if (-not [int]::TryParse($portText, [ref]$port) -or $port -ne 587) {
    throw 'SPRING_MAIL_PORT must be 587 for the supported Brevo STARTTLS configuration.'
}
if ($authenticationEnabled) {
    $null = Get-Setting -Name 'SPRING_MAIL_USERNAME'
    $null = Get-Setting -Name 'SPRING_MAIL_PASSWORD'
}
if (-not $authenticationEnabled -or -not $startTlsEnabled -or
        -not $startTlsRequired -or $sslEnabled) {
    throw 'Brevo smoke tests require SMTP authentication, required STARTTLS, and implicit SSL disabled.'
}

if ($recipient.Contains(',') -or $recipient.Contains(';')) {
    throw 'CAMPUSCONNECT_SMTP_TEST_RECIPIENT must contain exactly one email address.'
}
try {
    $recipientAddress = [System.Net.Mail.MailAddress]::new($recipient)
} catch {
    throw 'CAMPUSCONNECT_SMTP_TEST_RECIPIENT must be a valid email address.'
}
if ($recipientAddress.Address -cne $recipient -or
        $recipient -cne $recipient.Trim()) {
    throw 'CAMPUSCONNECT_SMTP_TEST_RECIPIENT must be a single bare email address.'
}
try {
    $senderAddress = [System.Net.Mail.MailAddress]::new($sender)
} catch {
    throw 'CAMPUSCONNECT_EMAIL_FROM must be a valid sender email address.'
}
if ($senderAddress.Address -cne $sender -or
        $sender -cne $sender.Trim()) {
    throw 'CAMPUSCONNECT_EMAIL_FROM must be a single bare email address.'
}
if ([string]::Equals(
        $senderAddress.Address,
        $recipientAddress.Address,
        [System.StringComparison]::OrdinalIgnoreCase)) {
    throw 'The sender and smoke-test recipient must be different email addresses.'
}

$frontendUri = $null
$isLocalViteUrl = [string]::Equals(
    $frontendUrl,
    'http://localhost:5173',
    [System.StringComparison]::Ordinal)
if (-not $isLocalViteUrl -and
        (-not [System.Uri]::TryCreate($frontendUrl, [System.UriKind]::Absolute, [ref]$frontendUri) -or
                $frontendUri.Scheme -ne 'https' -or
                [string]::IsNullOrWhiteSpace($frontendUri.Host) -or
                -not [string]::IsNullOrEmpty($frontendUri.Query) -or
                -not [string]::IsNullOrEmpty($frontendUri.Fragment))) {
    throw 'CAMPUSCONNECT_FRONTEND_BASE_URL must be an absolute HTTPS URL or exactly http://localhost:5173.'
}

Assert-PositiveInteger -Name 'CAMPUSCONNECT_SMTP_CONNECTION_TIMEOUT_MS'
Assert-PositiveInteger -Name 'CAMPUSCONNECT_SMTP_READ_TIMEOUT_MS'
Assert-PositiveInteger -Name 'CAMPUSCONNECT_SMTP_WRITE_TIMEOUT_MS'

$maven = Get-Command mvn -ErrorAction SilentlyContinue
if ($null -eq $maven) {
    throw 'Maven (mvn) was not found on PATH.'
}

Write-Host 'This will send exactly one SMTP smoke-test email via Brevo to the configured test recipient.'
Write-Host 'No application workflow, database, or migration will be run.'
$confirmation = Read-Host 'Type SEND to confirm this one-message test'
if ($confirmation -cne 'SEND') {
    throw 'Confirmation did not match; no email was sent.'
}

$childEnvironment = @{
    'SPRING_MAIL_HOST' = $hostName
    'SPRING_MAIL_PORT' = [string]$port
    'SPRING_MAIL_USERNAME' = Get-Setting -Name 'SPRING_MAIL_USERNAME' -DefaultValue ''
    'SPRING_MAIL_PASSWORD' = Get-Setting -Name 'SPRING_MAIL_PASSWORD' -DefaultValue ''
    'CAMPUSCONNECT_EMAIL_FROM' = $sender
    'CAMPUSCONNECT_EMAIL_FROM_NAME' = Get-Setting -Name 'CAMPUSCONNECT_EMAIL_FROM_NAME' -DefaultValue 'CampusConnect'
    'CAMPUSCONNECT_FRONTEND_BASE_URL' = $frontendUrl
    'CAMPUSCONNECT_SMTP_TEST_RECIPIENT' = $recipient
    'CAMPUSCONNECT_SMTP_SMOKE_TEST_AUTHORIZED' = 'true'
    'CAMPUSCONNECT_SMTP_AUTH_ENABLED' = [string]$authenticationEnabled.ToString().ToLowerInvariant()
    'CAMPUSCONNECT_SMTP_STARTTLS_ENABLED' = [string]$startTlsEnabled.ToString().ToLowerInvariant()
    'CAMPUSCONNECT_SMTP_STARTTLS_REQUIRED' = [string]$startTlsRequired.ToString().ToLowerInvariant()
    'CAMPUSCONNECT_SMTP_SSL_ENABLED' = [string]$sslEnabled.ToString().ToLowerInvariant()
    'CAMPUSCONNECT_SMTP_CONNECTION_TIMEOUT_MS' = Get-Setting -Name 'CAMPUSCONNECT_SMTP_CONNECTION_TIMEOUT_MS' -DefaultValue '5000'
    'CAMPUSCONNECT_SMTP_READ_TIMEOUT_MS' = Get-Setting -Name 'CAMPUSCONNECT_SMTP_READ_TIMEOUT_MS' -DefaultValue '5000'
    'CAMPUSCONNECT_SMTP_WRITE_TIMEOUT_MS' = Get-Setting -Name 'CAMPUSCONNECT_SMTP_WRITE_TIMEOUT_MS' -DefaultValue '5000'
}

$mavenArguments = @(
    '-Pintegration-tests',
    'test-compile',
    'failsafe:integration-test',
    'failsafe:verify',
    '-Dit.test=SmtpProviderSmokeTestIT',
    '-Dcampusconnect.smtp-smoke-test=true'
)

$diagnosticDirectory = Join-Path $backendDirectory 'target\smtp-diagnostics'
Initialize-SmtpDiagnosticDirectory -Path $diagnosticDirectory
$runId = [DateTime]::UtcNow.ToString('yyyyMMddTHHmmssfffZ') + '-' +
    [Guid]::NewGuid().ToString('N')
$diagnosticPath = New-SmtpDiagnosticFile `
    -Directory $diagnosticDirectory `
    -Name "smtp-maven-$runId.log"
$summaryPath = New-SmtpDiagnosticFile `
    -Directory $diagnosticDirectory `
    -Name "smtp-summary-$runId.txt"

$failsafeReportsDirectory = Join-Path $backendDirectory 'target\failsafe-reports'
$smtpFailsafeReportPath = Join-Path $failsafeReportsDirectory `
    'TEST-com.campusconnect.notification.email.SmtpProviderSmokeTestIT.xml'
$previousReportArchive = Copy-SmtpFailsafeReports `
    -SourceDirectory $failsafeReportsDirectory `
    -DestinationDirectory $diagnosticDirectory `
    -Prefix "before-$runId"
$previousReportPaths = @($previousReportArchive.Paths)
$reportArchiveFailed = $previousReportArchive.FailedReportNames.Count -gt 0
if ($reportArchiveFailed) {
    throw 'Existing Failsafe reports could not be archived; no Maven process was started.'
}
$baselineReportHash = ''
$baselineReportLastWriteTimeUtc = $null
if (Test-Path -LiteralPath $smtpFailsafeReportPath -PathType Leaf) {
    $baselineReportFile = Get-Item -LiteralPath $smtpFailsafeReportPath
    $baselineReportHash = (Get-FileHash -LiteralPath $smtpFailsafeReportPath -Algorithm SHA256).Hash
    $baselineReportLastWriteTimeUtc = $baselineReportFile.LastWriteTimeUtc
}

$startGateName = 'Local\CampusConnect-SMTP-Smoke-' + [Guid]::NewGuid().ToString('N')
$startGate = [System.Threading.EventWaitHandle]::new(
    $false,
    [System.Threading.EventResetMode]::ManualReset,
    $startGateName)
$bootstrapScript = @'
$ErrorActionPreference = 'Stop'
$gate = [System.Threading.EventWaitHandle]::OpenExisting('__START_GATE__')
try {
    $gate.WaitOne() | Out-Null
} finally {
    $gate.Dispose()
}
$mavenSource = $env:CAMPUSCONNECT_SMOKE_MAVEN_SOURCE
Remove-Item Env:\CAMPUSCONNECT_SMOKE_MAVEN_SOURCE -ErrorAction SilentlyContinue
$mavenArguments = @(
    '-Pintegration-tests',
    'test-compile',
    'failsafe:integration-test',
    'failsafe:verify',
    '-Dit.test=SmtpProviderSmokeTestIT',
    '-Dcampusconnect.smtp-smoke-test=true'
)
& $mavenSource @mavenArguments
exit $LASTEXITCODE
'@.Replace('__START_GATE__', $startGateName)
$encodedBootstrap = [Convert]::ToBase64String(
    [System.Text.Encoding]::Unicode.GetBytes($bootstrapScript))

$processInfo = New-Object System.Diagnostics.ProcessStartInfo
$processInfo.FileName = [System.Diagnostics.Process]::GetCurrentProcess().MainModule.FileName
$processInfo.Arguments = '-NoProfile -NonInteractive -EncodedCommand ' + $encodedBootstrap
$processInfo.WorkingDirectory = $backendDirectory
$processInfo.UseShellExecute = $false
$processInfo.CreateNoWindow = $true
$processInfo.RedirectStandardOutput = $true
$processInfo.RedirectStandardError = $true
$childEnvironment.Keys | ForEach-Object {
    $processInfo.EnvironmentVariables[$_] = [string]$childEnvironment[$_]
}
$processInfo.EnvironmentVariables['CAMPUSCONNECT_SMOKE_MAVEN_SOURCE'] = $maven.Source

$process = New-Object System.Diagnostics.Process
$process.StartInfo = $processInfo
$job = $null
$exitCode = $null
$exitCodeCaptured = $false
$processStarted = $false
$processAssignedToJob = $false
$startGateReleased = $false
$stdout = ''
$stderr = ''
$stdoutTask = $null
$stderrTask = $null
$processExceptionClass = ''
$stopConfirmed = $true
$diagnosticSaveFailed = $false
$postRunReportPaths = @()
try {
    $job = New-SmtpProcessJob
    if (-not $process.Start()) {
        throw 'Maven could not be started.'
    }
    $processStarted = $true
    $job.Assign($process)
    $processAssignedToJob = $true
    $startGate.Set() | Out-Null
    $startGateReleased = $true
    $stdoutTask = $process.StandardOutput.ReadToEndAsync()
    $stderrTask = $process.StandardError.ReadToEndAsync()
    $capture = Get-SmtpProcessOutput `
        -Process $process `
        -StdoutTask $stdoutTask `
        -StderrTask $stderrTask
    $exitCode = $capture.ExitCode
    $exitCodeCaptured = $true
    $stdout = $capture.Stdout
    $stderr = $capture.Stderr
    if ($capture.CollectionExceptionClasses.Count -gt 0) {
        $processExceptionClass = $capture.CollectionExceptionClasses[0]
    }
} catch {
    $processExceptionClass = $_.Exception.GetType().FullName
    if ($processStarted -and $process.HasExited -and -not $exitCodeCaptured) {
        try {
            $exitCode = $process.ExitCode
            $exitCodeCaptured = $true
        } catch {
            $processExceptionClass = $_.Exception.GetType().FullName
        }
    } elseif ($processStarted -and -not $process.HasExited) {
        try {
            if ($processAssignedToJob) {
                $job.Terminate(1)
            } elseif (-not $startGateReleased) {
                $process.Kill()
            }
            $process.WaitForExit()
        } catch {
            $stopConfirmed = $false
        }
    }
} finally {
    if ($processStarted -and -not $process.HasExited) {
        try {
            if ($processAssignedToJob) {
                $job.Terminate(1)
            } elseif (-not $startGateReleased) {
                $process.Kill()
            }
            $process.WaitForExit()
        } catch {
            $stopConfirmed = $false
        }
    }
    if ($null -ne $job) {
        try {
            $job.Dispose()
        } catch {
            $stopConfirmed = $false
            try {
                $job.Terminate(1)
                $job.Dispose()
            } catch {
                $stopConfirmed = $false
            }
        }
    }
    if ($null -ne $stdoutTask -and $null -ne $stderrTask -and
            ($process.HasExited -or ($stdoutTask.IsCompleted -and $stderrTask.IsCompleted))) {
        try {
            $remainingOutput = Receive-SmtpOutputStreams `
                -StdoutTask $stdoutTask `
                -StderrTask $stderrTask
            if ([string]::IsNullOrEmpty($stdout)) {
                $stdout = $remainingOutput.Stdout
            }
            if ([string]::IsNullOrEmpty($stderr)) {
                $stderr = $remainingOutput.Stderr
            }
            if ($remainingOutput.CollectionExceptionClasses.Count -gt 0 -and
                    [string]::IsNullOrWhiteSpace($processExceptionClass)) {
                $processExceptionClass = $remainingOutput.CollectionExceptionClasses[0]
            }
        } catch {
            if ([string]::IsNullOrWhiteSpace($processExceptionClass)) {
                $processExceptionClass = $_.Exception.GetType().FullName
            }
        }
    } elseif ($null -ne $stdoutTask -or $null -ne $stderrTask) {
        $stopConfirmed = $false
    }
    try {
        Save-SmtpMavenOutput -Path $diagnosticPath -Stdout $stdout -Stderr $stderr
    } catch {
        $diagnosticSaveFailed = $true
    }
    try {
        $postRunReportArchive = Copy-SmtpFailsafeReports `
            -SourceDirectory $failsafeReportsDirectory `
            -DestinationDirectory $diagnosticDirectory `
            -Prefix "after-$runId"
        $postRunReportPaths = @($postRunReportArchive.Paths)
        if ($postRunReportArchive.FailedReportNames.Count -gt 0) {
            $reportArchiveFailed = $true
        }
    } catch {
        $reportArchiveFailed = $true
    }
    if ($null -ne $startGate) {
        $startGate.Dispose()
    }
    $process.Dispose()
}

$summary = Get-SmtpFailureSummary `
    -Stdout $stdout `
    -Stderr $stderr `
    -FailsafeReportPath $smtpFailsafeReportPath `
    -BaselineReportHash $baselineReportHash `
    -BaselineReportLastWriteTimeUtc $baselineReportLastWriteTimeUtc

$safeLines = [System.Collections.Generic.List[string]]::new()
$safeLines.Add("ExitCode=$exitCode")
$safeLines.Add("FailureStage=$($summary.Stage)")
$safeLines.Add("FreshFailsafeReport=$($summary.HasFreshReport)")
$safeLines.Add("Tests=$($summary.Tests);Failures=$($summary.Failures);Errors=$($summary.Errors);Skipped=$($summary.Skipped)")
$safeLines.Add('ExceptionClasses=' + ($summary.ExceptionClasses -join ','))
if (-not [string]::IsNullOrWhiteSpace($processExceptionClass) -and
        $processExceptionClass -match '^[A-Za-z0-9_.$]+$') {
    $safeLines.Add("ProcessExceptionClass=$processExceptionClass")
}
if (-not $stopConfirmed) {
    $safeLines.Add('MavenStopConfirmed=false')
}
foreach ($reportPath in $previousReportPaths) {
    $safeLines.Add("PreviousFailsafeReport=$reportPath")
}
foreach ($reportPath in $postRunReportPaths) {
    $safeLines.Add("CurrentFailsafeReport=$reportPath")
}
if ($reportArchiveFailed) {
    $safeLines.Add('FailsafeReportArchiveFailed=true')
}
try {
    [System.IO.File]::WriteAllLines(
        $summaryPath,
        $safeLines,
        (New-Object System.Text.UTF8Encoding($false)))
} catch {
    $diagnosticSaveFailed = $true
}

Write-Host "Maven output is stored in a current-user-only diagnostic file: $diagnosticPath"
if ($diagnosticSaveFailed) {
    Write-Host 'Warning: one or more diagnostic files could not be saved.'
}
if ($reportArchiveFailed) {
    Write-Host 'Warning: one or more Failsafe reports could not be archived.'
}
Write-Host "SMTP smoke-test stage: $($summary.Stage)"
if ($summary.HasFreshReport) {
    Write-Host (
        'Failsafe counts: tests={0}, failures={1}, errors={2}, skipped={3}.' -f
        $summary.Tests, $summary.Failures, $summary.Errors, $summary.Skipped)
    Write-Host "Failsafe result: $($summary.Result)"
} else {
    Write-Host 'No fresh Failsafe report was produced.'
}
if ($summary.ExceptionClasses.Count -gt 0) {
    Write-Host ('Safe exception class(es): ' + ($summary.ExceptionClasses -join ', '))
}
if (-not [string]::IsNullOrWhiteSpace($processExceptionClass) -and
        $processExceptionClass -match '^[A-Za-z0-9_.$]+$') {
    Write-Host "Maven process exception class: $processExceptionClass"
}
if (-not $stopConfirmed) {
    throw 'Maven was interrupted but could not be confirmed stopped. Do not retry until its process status is checked.'
}
if ($diagnosticSaveFailed) {
    throw 'Maven finished, but diagnostic preservation failed. Do not retry until the test inbox and provider activity are checked.'
}
if ($null -eq $exitCode -or $exitCode -ne 0) {
    throw 'SMTP smoke-test failed. Check the safe summary above and the restricted diagnostic file; do not retry until delivery status is checked.'
}
Write-Host 'SMTP smoke-test completed successfully.'

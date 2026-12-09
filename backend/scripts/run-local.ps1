<#
.SYNOPSIS
Starts the Spring Boot backend using the local backend\.env configuration.

.DESCRIPTION
Validates required local settings before launching Maven. LocalMailCapture uses a loopback mail
capture service; LocalNoMail intentionally disables email delivery for local development.

.PARAMETER ValidateOnly
Checks required configuration without starting the application.

.PARAMETER LocalMailCapture
Starts with the local Mailpit profile. Database, JWT, and email outbox encryption settings remain
required; SMTP provider credentials are not used.

.PARAMETER LocalNoMail
Starts with the local no-mail profile. Database and JWT settings remain required.
#>
[CmdletBinding()]
param(
    [switch]$ValidateOnly,
    [switch]$LocalMailCapture,
    [switch]$LocalNoMail
)

$ErrorActionPreference = 'Stop'

if ($LocalMailCapture -and $LocalNoMail) {
    throw 'Choose either -LocalMailCapture or -LocalNoMail, not both.'
}

$localMailMode = $LocalMailCapture -or $LocalNoMail
$backendDirectory = Split-Path -Parent $PSScriptRoot
$environmentFile = Join-Path $backendDirectory '.env'
$requiredVariables = @(
    'DB_URL',
    'DB_USERNAME',
    'DB_PASSWORD',
    'CAMPUSCONNECT_JWT_SECRET',
    'CAMPUSCONNECT_JWT_ISSUER'
)
$mailVariables = @(
    'SPRING_MAIL_HOST',
    'SPRING_MAIL_PORT',
    'SPRING_MAIL_USERNAME',
    'SPRING_MAIL_PASSWORD',
    'CAMPUSCONNECT_EMAIL_FROM',
    'CAMPUSCONNECT_EMAIL_FROM_NAME',
    'CAMPUSCONNECT_FRONTEND_BASE_URL'
)
if (-not $localMailMode) {
    $requiredVariables += $mailVariables
}
if (-not $LocalNoMail) {
    $requiredVariables += 'CAMPUSCONNECT_EMAIL_OUTBOX_ENCRYPTION_KEY'
}

function Read-LocalEnvironmentFile {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Path
    )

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

if (-not (Test-Path -LiteralPath $environmentFile -PathType Leaf)) {
    throw 'The backend .env file was not found.'
}

$environmentValues = Read-LocalEnvironmentFile -Path $environmentFile
$missingVariables = @(
    $requiredVariables | Where-Object {
        -not $environmentValues.ContainsKey($_) -or
        [string]::IsNullOrWhiteSpace([string]$environmentValues[$_])
    }
)

if ($missingVariables.Count -gt 0) {
    throw ('Missing required .env keys: ' + ($missingVariables -join ', '))
}

if (-not $environmentValues['DB_URL'].StartsWith(
        'jdbc:mysql://',
        [System.StringComparison]::OrdinalIgnoreCase)) {
    throw 'DB_URL must use the MySQL JDBC URL format.'
}

if (-not $localMailMode) {
    $mailPort = 0
    if (-not [int]::TryParse([string]$environmentValues['SPRING_MAIL_PORT'], [ref]$mailPort)) {
        throw 'SPRING_MAIL_PORT must be a valid TCP port number.'
    }
    if ($mailPort -lt 1 -or $mailPort -gt 65535) {
        throw 'SPRING_MAIL_PORT must be a valid TCP port number.'
    }
}

$jwtSecretBytes = [System.Text.Encoding]::UTF8.GetByteCount([string]$environmentValues['CAMPUSCONNECT_JWT_SECRET'])
if ($jwtSecretBytes -lt 32) {
    throw 'CAMPUSCONNECT_JWT_SECRET must contain at least 32 UTF-8 bytes.'
}

if ($ValidateOnly) {
    Write-Output 'Configuration validation passed. All required keys are present and non-empty; values were not displayed.'
    return
}

$maven = Get-Command mvn -ErrorAction SilentlyContinue
if ($null -eq $maven) {
    throw 'Maven (mvn) was not found on PATH.'
}

$managedEnvironment = @($requiredVariables)
if ($localMailMode) {
    $managedEnvironment += @(
        'SPRING_PROFILES_ACTIVE',
        'SPRING_APPLICATION_JSON',
        'SPRING_MAIL_HOST',
        'SPRING_MAIL_PORT',
        'SPRING_MAIL_USERNAME',
        'SPRING_MAIL_PASSWORD',
        'SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH',
        'SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE',
        'CAMPUSCONNECT_EMAIL_FROM',
        'CAMPUSCONNECT_FRONTEND_BASE_URL'
    )
}
$managedEnvironment = @($managedEnvironment | Select-Object -Unique)

$originalEnvironment = @{}
foreach ($key in $managedEnvironment) {
    $originalEnvironment[$key] =
        [System.Environment]::GetEnvironmentVariable($key, 'Process')
}

$exitCode = 1
$locationPushed = $false

try {
    foreach ($key in $requiredVariables) {
        [System.Environment]::SetEnvironmentVariable(
            $key,
            [string]$environmentValues[$key],
            'Process')
    }

    if ($localMailMode) {
        $profileName = 'local-no-mail'
        if ($LocalMailCapture) {
            $profileName = 'local-mail-capture'
        }
        foreach ($key in $mailVariables) {
            [System.Environment]::SetEnvironmentVariable($key, $null, 'Process')
        }
        [System.Environment]::SetEnvironmentVariable(
            'SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH',
            $null,
            'Process')
        [System.Environment]::SetEnvironmentVariable(
            'SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE',
            $null,
            'Process')
        [System.Environment]::SetEnvironmentVariable(
            'SPRING_PROFILES_ACTIVE',
            $profileName,
            'Process')
        [System.Environment]::SetEnvironmentVariable(
            'SPRING_APPLICATION_JSON',
            $null,
            'Process')
    }

    Push-Location -LiteralPath $backendDirectory
    $locationPushed = $true
    & $maven.Source spring-boot:run
    if ($null -ne $LASTEXITCODE) {
        $exitCode = $LASTEXITCODE
    }
}
finally {
    if ($locationPushed) {
        Pop-Location
    }

    foreach ($key in $managedEnvironment) {
        [System.Environment]::SetEnvironmentVariable(
            $key,
            $originalEnvironment[$key],
            'Process')
    }
}

if ($exitCode -ne 0) {
    Write-Error "Maven exited with code $exitCode. Environment variables have been restored."
}

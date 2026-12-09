[CmdletBinding()]
param(
    [System.Security.SecureString]$DemoPassword
)

$ErrorActionPreference = 'Stop'
$backendDirectory = Split-Path -Parent $PSScriptRoot
$environmentFile = Join-Path $backendDirectory '.env'
$requiredVariables = @(
    'DB_URL',
    'DB_USERNAME',
    'DB_PASSWORD',
    'CAMPUSCONNECT_JWT_SECRET',
    'CAMPUSCONNECT_JWT_ISSUER'
)
$managedVariables = @(
    $requiredVariables
    'CAMPUSCONNECT_DEMO_SEED_PASSWORD',
    'CAMPUSCONNECT_DEMO_SEED_CONFIRM',
    'SPRING_MAIN_WEB_APPLICATION_TYPE',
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
        if ($key -notmatch '^[A-Za-z_][A-Za-z0-9_]*$' -or $values.ContainsKey($key)) {
            throw ".env contains an invalid or duplicate key at line $lineNumber."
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

$databaseMatch = [regex]::Match(
    [string]$environmentValues['DB_URL'],
    '^jdbc:mysql://(?<host>\[[^\]]+\]|[^:/?]+)(?::\d+)?/(?<database>[^?;]+)',
    [System.Text.RegularExpressions.RegexOptions]::IgnoreCase)
if (-not $databaseMatch.Success) {
    throw 'DB_URL must be a local MySQL JDBC URL.'
}
$databaseHost = $databaseMatch.Groups['host'].Value
if ($databaseHost.StartsWith('[')) {
    $databaseHost = $databaseHost.Substring(1, $databaseHost.Length - 2)
}
$databaseName = $databaseMatch.Groups['database'].Value
if (@('localhost', '127.0.0.1', '::1') -notcontains $databaseHost.ToLowerInvariant() -or
        $databaseName -cne 'campusconnect_v2_dev') {
    throw 'Demo seeding is restricted to the local campusconnect_v2_dev database.'
}

if ([System.Text.Encoding]::UTF8.GetByteCount(
        [string]$environmentValues['CAMPUSCONNECT_JWT_SECRET']) -lt 32) {
    throw 'CAMPUSCONNECT_JWT_SECRET must contain at least 32 UTF-8 bytes.'
}

if ($null -eq $DemoPassword) {
    $DemoPassword = Read-Host `
        -Prompt 'Enter the shared demo password (12+ characters; re-use it for idempotent runs)' `
        -AsSecureString
}
$passwordPointer = [IntPtr]::Zero
$plainPassword = $null
$originalEnvironment = @{}
$locationPushed = $false
$exitCode = 1

try {
    $passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($DemoPassword)
    $plainPassword = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
    if ($plainPassword.Length -lt 12 -or
            [System.Text.Encoding]::UTF8.GetByteCount($plainPassword) -gt 72) {
        throw 'The demo password must be at least 12 characters and no more than 72 UTF-8 bytes.'
    }

    foreach ($key in $managedVariables) {
        $originalEnvironment[$key] =
            [System.Environment]::GetEnvironmentVariable($key, 'Process')
    }

    foreach ($key in $requiredVariables) {
        [System.Environment]::SetEnvironmentVariable(
            $key,
            [string]$environmentValues[$key],
            'Process')
    }
    [System.Environment]::SetEnvironmentVariable(
        'CAMPUSCONNECT_DEMO_SEED_PASSWORD',
        $plainPassword,
        'Process')
    [System.Environment]::SetEnvironmentVariable(
        'CAMPUSCONNECT_DEMO_SEED_CONFIRM',
        'true',
        'Process')
    [System.Environment]::SetEnvironmentVariable(
        'SPRING_MAIN_WEB_APPLICATION_TYPE',
        'none',
        'Process')
    [System.Environment]::SetEnvironmentVariable(
        'SPRING_PROFILES_ACTIVE',
        'demo-seed,local-no-mail',
        'Process')

    foreach ($key in $managedVariables) {
        if ($key -notin $requiredVariables -and
                $key -notin @(
                    'CAMPUSCONNECT_DEMO_SEED_PASSWORD',
                    'CAMPUSCONNECT_DEMO_SEED_CONFIRM',
                    'SPRING_MAIN_WEB_APPLICATION_TYPE',
                    'SPRING_PROFILES_ACTIVE')) {
            [System.Environment]::SetEnvironmentVariable($key, $null, 'Process')
        }
    }

    $maven = Get-Command mvn -ErrorAction SilentlyContinue
    if ($null -eq $maven) {
        throw 'Maven (mvn) was not found on PATH.'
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
    foreach ($key in $originalEnvironment.Keys) {
        [System.Environment]::SetEnvironmentVariable(
            $key,
            $originalEnvironment[$key],
            'Process')
    }
    if ($passwordPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
    }
}

if ($exitCode -ne 0) {
    throw "Demo seeding failed with exit code $exitCode. No demo credentials were displayed."
}

Write-Output 'Demo accounts (all share the password entered above):'
@(
    'demo.faculty01@campusconnect.test',
    'demo.faculty02@campusconnect.test',
    'demo.faculty03@campusconnect.test',
    'demo.faculty04@campusconnect.test',
    'demo.faculty05@campusconnect.test',
    'demo.student01@campusconnect.test',
    'demo.student02@campusconnect.test',
    'demo.student03@campusconnect.test',
    'demo.student04@campusconnect.test',
    'demo.student05@campusconnect.test',
    'demo.student06@campusconnect.test'
) | ForEach-Object { Write-Output $_ }
Write-Output "Shared demo password: $plainPassword"

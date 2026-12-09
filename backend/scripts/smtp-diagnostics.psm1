if (-not ('CampusConnect.SmtpProcessJob' -as [type])) {
    Add-Type -TypeDefinition @'
using System;
using System.ComponentModel;
using System.Diagnostics;
using System.Runtime.InteropServices;

namespace CampusConnect
{
    public sealed class SmtpProcessJob : IDisposable
    {
        private const uint JobObjectExtendedLimitInformation = 9;
        private const uint JobObjectLimitKillOnJobClose = 0x2000;
        private IntPtr handle;

        [StructLayout(LayoutKind.Sequential)]
        private struct BasicLimitInformation
        {
            public long PerProcessUserTimeLimit;
            public long PerJobUserTimeLimit;
            public uint LimitFlags;
            public UIntPtr MinimumWorkingSetSize;
            public UIntPtr MaximumWorkingSetSize;
            public uint ActiveProcessLimit;
            public UIntPtr Affinity;
            public uint PriorityClass;
            public uint SchedulingClass;
        }

        [StructLayout(LayoutKind.Sequential)]
        private struct IoCounters
        {
            public ulong ReadOperationCount;
            public ulong WriteOperationCount;
            public ulong OtherOperationCount;
            public ulong ReadTransferCount;
            public ulong WriteTransferCount;
            public ulong OtherTransferCount;
        }

        [StructLayout(LayoutKind.Sequential)]
        private struct ExtendedLimitInformation
        {
            public BasicLimitInformation BasicLimitInformation;
            public IoCounters IoInfo;
            public UIntPtr ProcessMemoryLimit;
            public UIntPtr JobMemoryLimit;
            public UIntPtr PeakProcessMemoryUsed;
            public UIntPtr PeakJobMemoryUsed;
        }

        [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
        private static extern IntPtr CreateJobObject(IntPtr jobAttributes, string name);

        [DllImport("kernel32.dll", SetLastError = true)]
        private static extern bool SetInformationJobObject(
            IntPtr job, uint informationClass, ref ExtendedLimitInformation information, uint length);

        [DllImport("kernel32.dll", SetLastError = true)]
        private static extern bool AssignProcessToJobObject(IntPtr job, IntPtr process);

        [DllImport("kernel32.dll", SetLastError = true)]
        private static extern bool TerminateJobObject(IntPtr job, uint exitCode);

        [DllImport("kernel32.dll", SetLastError = true)]
        private static extern bool CloseHandle(IntPtr handle);

        public SmtpProcessJob()
        {
            handle = CreateJobObject(IntPtr.Zero, null);
            if (handle == IntPtr.Zero)
                throw new Win32Exception(Marshal.GetLastWin32Error());

            var information = new ExtendedLimitInformation();
            information.BasicLimitInformation.LimitFlags = JobObjectLimitKillOnJobClose;
            if (!SetInformationJobObject(
                    handle,
                    JobObjectExtendedLimitInformation,
                    ref information,
                    (uint)Marshal.SizeOf(typeof(ExtendedLimitInformation))))
            {
                int error = Marshal.GetLastWin32Error();
                CloseHandle(handle);
                handle = IntPtr.Zero;
                throw new Win32Exception(error);
            }
        }

        public void Assign(Process process)
        {
            if (process == null)
                throw new ArgumentNullException("process");
            if (handle == IntPtr.Zero)
                throw new ObjectDisposedException("SmtpProcessJob");
            if (!AssignProcessToJobObject(handle, process.Handle))
                throw new Win32Exception(Marshal.GetLastWin32Error());
        }

        public void Terminate(uint exitCode)
        {
            if (handle == IntPtr.Zero)
                return;
            if (!TerminateJobObject(handle, exitCode))
                throw new Win32Exception(Marshal.GetLastWin32Error());
        }

        public void Dispose()
        {
            if (handle == IntPtr.Zero)
                return;
            if (!CloseHandle(handle))
                throw new Win32Exception(Marshal.GetLastWin32Error());
            handle = IntPtr.Zero;
        }
    }
}
'@
}

function Set-SmtpDiagnosticAcl {
    param(
        [Parameter(Mandatory = $true)][string]$Path,
        [switch]$Directory
    )

    $currentUser = [System.Security.Principal.WindowsIdentity]::GetCurrent().User
    if ($Directory) {
        $acl = New-Object System.Security.AccessControl.DirectorySecurity
        $acl.SetAccessRuleProtection($true, $false)
        $rule = [System.Security.AccessControl.FileSystemAccessRule]::new(
            $currentUser,
            [System.Security.AccessControl.FileSystemRights]::FullControl,
            [System.Security.AccessControl.InheritanceFlags]::ContainerInherit -bor
                [System.Security.AccessControl.InheritanceFlags]::ObjectInherit,
            [System.Security.AccessControl.PropagationFlags]::None,
            [System.Security.AccessControl.AccessControlType]::Allow)
    } else {
        $acl = New-Object System.Security.AccessControl.FileSecurity
        $acl.SetAccessRuleProtection($true, $false)
        $rule = [System.Security.AccessControl.FileSystemAccessRule]::new(
            $currentUser,
            [System.Security.AccessControl.FileSystemRights]::FullControl,
            [System.Security.AccessControl.AccessControlType]::Allow)
    }

    $acl.AddAccessRule($rule)
    Set-Acl -LiteralPath $Path -AclObject $acl
}

function Initialize-SmtpDiagnosticDirectory {
    param([Parameter(Mandatory = $true)][string]$Path)

    if (-not (Test-Path -LiteralPath $Path -PathType Container)) {
        New-Item -ItemType Directory -Path $Path -Force | Out-Null
    }
    Set-SmtpDiagnosticAcl -Path $Path -Directory

    $existingItems = @(Get-ChildItem -LiteralPath $Path -Force -Recurse)
    foreach ($item in $existingItems) {
        if (($item.Attributes -band [System.IO.FileAttributes]::ReparsePoint) -ne 0) {
            throw 'Diagnostic directory cannot contain reparse points.'
        }
        Set-SmtpDiagnosticAcl -Path $item.FullName -Directory:$item.PSIsContainer
    }
}

function New-SmtpDiagnosticFile {
    param(
        [Parameter(Mandatory = $true)][string]$Directory,
        [Parameter(Mandatory = $true)][string]$Name
    )

    $path = Join-Path $Directory $Name
    New-Item -ItemType File -Path $path -ErrorAction Stop | Out-Null
    Set-SmtpDiagnosticAcl -Path $path
    return $path
}

function New-SmtpProcessJob {
    return [CampusConnect.SmtpProcessJob]::new()
}

function Get-SmtpProcessOutput {
    param(
        [Parameter(Mandatory = $true)][System.Diagnostics.Process]$Process,
        [Parameter(Mandatory = $true)][System.Threading.Tasks.Task[string]]$StdoutTask,
        [Parameter(Mandatory = $true)][System.Threading.Tasks.Task[string]]$StderrTask
    )

    $Process.WaitForExit()
    $exitCode = $Process.ExitCode
    $output = Receive-SmtpOutputStreams -StdoutTask $StdoutTask -StderrTask $StderrTask

    [pscustomobject]@{
        ExitCode = $exitCode
        Stdout = $output.Stdout
        Stderr = $output.Stderr
        CollectionExceptionClasses = $output.CollectionExceptionClasses
    }
}

function Receive-SmtpOutputStreams {
    param(
        [Parameter(Mandatory = $true)][System.Threading.Tasks.Task[string]]$StdoutTask,
        [Parameter(Mandatory = $true)][System.Threading.Tasks.Task[string]]$StderrTask
    )

    $stdout = ''
    $stderr = ''
    $collectionErrors = [System.Collections.Generic.List[string]]::new()

    try {
        $stdout = $StdoutTask.GetAwaiter().GetResult()
    } catch {
        $exception = $_.Exception
        while ($null -ne $exception.InnerException -and
                $exception.InnerException -ne $exception) {
            $exception = $exception.InnerException
        }
        $collectionErrors.Add($exception.GetType().FullName)
    }
    try {
        $stderr = $StderrTask.GetAwaiter().GetResult()
    } catch {
        $exception = $_.Exception
        while ($null -ne $exception.InnerException -and
                $exception.InnerException -ne $exception) {
            $exception = $exception.InnerException
        }
        $collectionErrors.Add($exception.GetType().FullName)
    }

    [pscustomobject]@{
        Stdout = $stdout
        Stderr = $stderr
        CollectionExceptionClasses = @($collectionErrors)
    }
}

function Save-SmtpMavenOutput {
    param(
        [Parameter(Mandatory = $true)][string]$Path,
        [Parameter(Mandatory = $true)][AllowEmptyString()][string]$Stdout,
        [Parameter(Mandatory = $true)][AllowEmptyString()][string]$Stderr
    )

    $content = [System.Text.StringBuilder]::new()
    [void]$content.AppendLine('===== MAVEN STDOUT =====')
    [void]$content.Append($Stdout)
    [void]$content.AppendLine()
    [void]$content.AppendLine('===== MAVEN STDERR =====')
    [void]$content.Append($Stderr)
    [System.IO.File]::WriteAllText(
        $Path,
        $content.ToString(),
        (New-Object System.Text.UTF8Encoding($false)))
}

function Copy-SmtpFailsafeReport {
    param(
        [Parameter(Mandatory = $true)][string]$SourcePath,
        [Parameter(Mandatory = $true)][string]$DestinationPath
    )

    if (-not (Test-Path -LiteralPath $SourcePath -PathType Leaf)) {
        return $false
    }
    Copy-Item -LiteralPath $SourcePath -Destination $DestinationPath -ErrorAction Stop
    Set-SmtpDiagnosticAcl -Path $DestinationPath
    return $true
}

function Copy-SmtpFailsafeReports {
    param(
        [Parameter(Mandatory = $true)][string]$SourceDirectory,
        [Parameter(Mandatory = $true)][string]$DestinationDirectory,
        [Parameter(Mandatory = $true)][string]$Prefix
    )

    $archivedPaths = [System.Collections.Generic.List[string]]::new()
    $failedReportNames = [System.Collections.Generic.List[string]]::new()
    $reportNames = @(
        'TEST-com.campusconnect.notification.email.SmtpProviderSmokeTestIT.xml',
        'failsafe-summary.xml'
    )
    foreach ($reportName in $reportNames) {
        $sourcePath = Join-Path $SourceDirectory $reportName
        $destinationPath = Join-Path $DestinationDirectory "$Prefix-$reportName"
        try {
            if (Copy-SmtpFailsafeReport `
                    -SourcePath $sourcePath `
                    -DestinationPath $destinationPath) {
                $archivedPaths.Add($destinationPath)
            }
        } catch {
            $failedReportNames.Add($reportName)
        }
    }
    [pscustomobject]@{
        Paths = @($archivedPaths)
        FailedReportNames = @($failedReportNames)
    }
}

function Get-SmtpFailureSummary {
    param(
        [Parameter(Mandatory = $true)][AllowEmptyString()][string]$Stdout,
        [Parameter(Mandatory = $true)][AllowEmptyString()][string]$Stderr,
        [Parameter(Mandatory = $true)][string]$FailsafeReportPath,
        [AllowEmptyString()][string]$BaselineReportHash = '',
        $BaselineReportLastWriteTimeUtc = $null
    )

    $summary = [ordered]@{
        Stage = 'Maven process'
        Tests = 0
        Failures = 0
        Errors = 0
        Skipped = 0
        Result = 'unknown'
        ExceptionClasses = @()
        HasFreshReport = $false
    }

    if (Test-Path -LiteralPath $FailsafeReportPath -PathType Leaf) {
        $reportFile = Get-Item -LiteralPath $FailsafeReportPath
        $reportHash = (Get-FileHash -LiteralPath $FailsafeReportPath -Algorithm SHA256).Hash
        $hashChanged = -not [string]::IsNullOrWhiteSpace($BaselineReportHash) -and
            -not [string]::Equals(
                $reportHash,
                $BaselineReportHash,
                [System.StringComparison]::OrdinalIgnoreCase)
        $writeTimeChanged = $null -ne $BaselineReportLastWriteTimeUtc -and
            $reportFile.LastWriteTimeUtc -ne $BaselineReportLastWriteTimeUtc
        $isFreshReport = [string]::IsNullOrWhiteSpace($BaselineReportHash) -or
            $hashChanged -or $writeTimeChanged
        if ($isFreshReport) {
            $xml = New-Object System.Xml.XmlDocument
            $xml.XmlResolver = $null
            $xml.Load($FailsafeReportPath)
            $suite = $xml.DocumentElement
            if ($null -ne $suite -and $suite.Name -eq 'testsuite') {
                $summary.Tests = [int]$suite.GetAttribute('tests')
                $summary.Failures = [int]$suite.GetAttribute('failures')
                $summary.Errors = [int]$suite.GetAttribute('errors')
                $summary.Skipped = [int]$suite.GetAttribute('skipped')
                if ($summary.Failures -gt 0 -or $summary.Errors -gt 0) {
                    $summary.Result = 'failed'
                } elseif ($summary.Tests -gt 0 -and $summary.Skipped -eq $summary.Tests) {
                    $summary.Result = 'skipped'
                } elseif ($summary.Tests -gt 0) {
                    $summary.Result = 'passed'
                }
                $summary.HasFreshReport = $true

                $summary.ExceptionClasses = @(
                    $xml.SelectNodes('/testsuite/testcase/failure | /testsuite/testcase/error') |
                        ForEach-Object { $_.GetAttribute('type') } |
                        Where-Object { $_ -match '^[A-Za-z0-9_.$]+$' } |
                        Select-Object -Unique
                )
                if ($summary.Failures -gt 0 -or $summary.Errors -gt 0) {
                    $summary.Stage = 'Failsafe test execution'
                }
            }
        }
    }

    $combinedOutput = $Stdout + [Environment]::NewLine + $Stderr
    $goalMatch = [regex]::Match(
        $combinedOutput,
        '(?m)^\[ERROR\] Failed to execute goal org\.apache\.maven\.plugins:maven-(compiler|surefire|failsafe)-plugin:[A-Za-z0-9_.-]+:(compile|testCompile|test|integration-test|verify)(?=\s|$)')
    if ($goalMatch.Success -and
            -not ($summary.HasFreshReport -and ($summary.Failures -gt 0 -or $summary.Errors -gt 0))) {
        $summary.Stage = 'Maven maven-{0}-plugin:{1}' -f $goalMatch.Groups[1].Value, $goalMatch.Groups[2].Value
    }

    return [pscustomobject]$summary
}

Export-ModuleMember -Function `
    Copy-SmtpFailsafeReport, `
    Get-SmtpFailureSummary, `
    Get-SmtpProcessOutput, `
    Initialize-SmtpDiagnosticDirectory, `
    New-SmtpDiagnosticFile, `
    New-SmtpProcessJob, `
    Receive-SmtpOutputStreams, `
    Save-SmtpMavenOutput, `
    Copy-SmtpFailsafeReports, `
    Set-SmtpDiagnosticAcl

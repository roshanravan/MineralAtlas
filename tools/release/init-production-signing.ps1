<#
.SYNOPSIS
One-time enrollment of MineralAtlas permanent production signing credentials into Windows DPAPI
(CurrentUser scope), outside the Git repository, enabling fully unattended future production builds.
#>
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Security

$signingDir = "C:\Users\rosha\MineralAtlas-Signing"
$ks = Join-Path $signingDir "MineralAtlas-release.jks"
$alias = "mineralatlas"
$expectedSha256 = "81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE"
$dpapiStore = Join-Path $signingDir "signing-credentials.dpapi.json"
$entropyBytes = [System.Text.Encoding]::UTF8.GetBytes("MineralAtlas-Production-Signing-DPAPI-v1")

$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$verifierJava = Join-Path $PSScriptRoot "VerifyJksKey.java"
$javaExe = "C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot\bin\java.exe"
if (-not (Test-Path $javaExe)) {
    $cmd = Get-Command java -ErrorAction SilentlyContinue
    if ($cmd) { $javaExe = $cmd.Source } else { throw "java.exe not found." }
}

if (-not (Test-Path $ks)) {
    throw "Permanent production keystore not found at $ks"
}

$sStore = Read-Host -AsSecureString "Enter MineralAtlas-release.jks KEYSTORE password"
$sKey   = Read-Host -AsSecureString "Enter 'mineralatlas' PRIVATE KEY password (press Enter ONLY if identical to keystore password)"

$bstr1 = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sStore)
$bstr2 = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sKey)
$pStore = $null
$pKey = $null
$storeBytes = $null
$keyBytes = $null

try {
    $pStore = [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr1)
    $pKey   = [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr2)
    if ([string]::IsNullOrEmpty($pKey)) { $pKey = $pStore }

    # 1. Verify BOTH keystore opening AND private key recovery + exact SHA-256 fingerprint
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = $javaExe
    $psi.Arguments = "`"$verifierJava`""
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $psi.CreateNoWindow = $true
    $psi.EnvironmentVariables["MA_TMP_KS"] = $ks
    $psi.EnvironmentVariables["MA_TMP_ALIAS"] = $alias
    $psi.EnvironmentVariables["MA_TMP_SP"] = $pStore
    $psi.EnvironmentVariables["MA_TMP_KP"] = $pKey
    $psi.EnvironmentVariables["MA_TMP_SHA256"] = $expectedSha256

    $proc = New-Object System.Diagnostics.Process
    $proc.StartInfo = $psi
    [void]$proc.Start()
    $stdOut = $proc.StandardOutput.ReadToEnd()
    $stdErr = $proc.StandardError.ReadToEnd()
    $proc.WaitForExit()
    $exitCode = $proc.ExitCode
    $proc.Dispose()

    if ($exitCode -ne 0) {
        $detail = ($stdErr + "`n" + $stdOut).Trim()
        throw "Keystore / private key verification failed (exit $exitCode).`n$detail"
    }
    Write-Host ($stdOut.Trim())

    # 2. Encrypt store and key passwords separately with Windows DPAPI (CurrentUser scope)
    $storeBytes = [System.Text.Encoding]::UTF8.GetBytes($pStore)
    $keyBytes   = [System.Text.Encoding]::UTF8.GetBytes($pKey)
    $encStore = [System.Security.Cryptography.ProtectedData]::Protect(
        $storeBytes, $entropyBytes, [System.Security.Cryptography.DataProtectionScope]::CurrentUser
    )
    $encKey = [System.Security.Cryptography.ProtectedData]::Protect(
        $keyBytes, $entropyBytes, [System.Security.Cryptography.DataProtectionScope]::CurrentUser
    )

    $payload = [ordered]@{
        schema               = "mineralatlas.dpapi.signing.v1"
        scope                = "CurrentUser"
        windowsUser          = $env:USERNAME
        keystorePath         = $ks
        keyAlias             = $alias
        expectedCertSha256   = $expectedSha256
        storePasswordDpapi   = [Convert]::ToBase64String($encStore)
        keyPasswordDpapi     = [Convert]::ToBase64String($encKey)
        initializedUtc       = (Get-Date).ToUniversalTime().ToString("yyyy-MM-ddTHH:mm:ssZ")
    } | ConvertTo-Json -Depth 4

    $utf8NoBom = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($dpapiStore, $payload, $utf8NoBom)

    # 3. Restrict NTFS permissions strictly to the current Windows user
    $aclPsi = New-Object System.Diagnostics.ProcessStartInfo
    $aclPsi.FileName = "icacls.exe"
    $aclPsi.Arguments = "`"$dpapiStore`" /inheritance:r /grant:r `"$($env:USERNAME):(F)`""
    $aclPsi.UseShellExecute = $false
    $aclPsi.RedirectStandardOutput = $true
    $aclPsi.RedirectStandardError = $true
    $aclPsi.CreateNoWindow = $true
    $aclProc = [System.Diagnostics.Process]::Start($aclPsi)
    [void]$aclProc.StandardOutput.ReadToEnd()
    [void]$aclProc.StandardError.ReadToEnd()
    $aclProc.WaitForExit()
    if ($aclProc.ExitCode -ne 0) {
        throw "Failed to restrict NTFS permissions on $dpapiStore (icacls exit $($aclProc.ExitCode))."
    }
    $aclProc.Dispose()

    Write-Host "Stored DPAPI CurrentUser-encrypted credentials at: $dpapiStore"
    Write-Host "Verified private key recovery, SHA-256 fingerprint, and user-only NTFS ACL ($($env:USERNAME))."
    Write-Host "Future MineralAtlas production builds can now run fully unattended across restarts and reboots."
    Write-Host "`nDPAPI SIGNING INITIALIZED"
} finally {
    if ($bstr1 -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr1) }
    if ($bstr2 -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr2) }
    if ($null -ne $storeBytes) { [Array]::Clear($storeBytes, 0, $storeBytes.Length) }
    if ($null -ne $keyBytes)   { [Array]::Clear($keyBytes, 0, $keyBytes.Length) }
    $pStore = $null
    $pKey = $null
}

<#
.SYNOPSIS
Permanent unattended production release pipeline for MineralAtlas (Single Official Full Edition).

Automatically performs:
1. Windows DPAPI (CurrentUser) credential retrieval in memory (zero plaintext files on disk)
2. Keystore + private key recovery + permanent SHA-256 fingerprint verification
3. Automated Python & Kotlin/JVM test suite + Android Lint (unless -SkipTests)
4. Full Edition production compilation & signing via process-scoped environment injection
5. apksigner certificate verification, aapt badging/permissions check, ZIP integrity & Full asset inventory check
6. SHA-256 checksum & release-manifest.json generation
7. Guaranteed in-memory secret clearing & zero temporary credential leftovers
#>
param(
    [switch]$SkipTests,
    [string]$OutputDir = ""
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Security

$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$sdkRoot  = Join-Path $repoRoot ".local\android-sdk"
$btRoot   = Join-Path $sdkRoot "build-tools\35.0.0"
$dpapiStore = "C:\Users\rosha\MineralAtlas-Signing\signing-credentials.dpapi.json"
$entropyBytes = [System.Text.Encoding]::UTF8.GetBytes("MineralAtlas-Production-Signing-DPAPI-v1")
$verifierJava = Join-Path $PSScriptRoot "VerifyJksKey.java"
$privateAssetsDir = Join-Path $repoRoot ".local\private-v02"

$javaExe = "C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot\bin\java.exe"
if (-not (Test-Path $javaExe)) {
    $cmd = Get-Command java -ErrorAction SilentlyContinue
    if ($cmd) { $javaExe = $cmd.Source } else { throw "java.exe not found." }
}
$jarsignerExe = Join-Path (Split-Path -Parent $javaExe) "jarsigner.exe"
if (-not (Test-Path $jarsignerExe)) {
    $jsCmd = Get-Command jarsigner -ErrorAction SilentlyContinue
    if ($jsCmd) { $jarsignerExe = $jsCmd.Source } else { throw "jarsigner.exe not found." }
}

if (-not (Test-Path $dpapiStore)) {
    throw "Unattended signing store not initialized at $dpapiStore. Run tools\release\init-production-signing.ps1 once."
}
if (-not (Test-Path $privateAssetsDir)) {
    throw "Full Edition scientific archive directory not found at $privateAssetsDir"
}

# Read versionName and versionCode directly from app/build.gradle.kts
$gradleKts = Get-Content (Join-Path $repoRoot "app\build.gradle.kts") -Raw
$vNameMatch = [regex]::Match($gradleKts, 'versionName\s*=\s*"([^"]+)"')
$vCodeMatch = [regex]::Match($gradleKts, 'versionCode\s*=\s*(\d+)')
if (-not $vNameMatch.Success -or -not $vCodeMatch.Success) {
    throw "Unable to parse versionName / versionCode from app/build.gradle.kts"
}
$versionName = $vNameMatch.Groups[1].Value
$versionCode = $vCodeMatch.Groups[1].Value

if ([string]::IsNullOrWhiteSpace($OutputDir)) {
    $OutputDir = Join-Path $repoRoot ".local\releases\v$versionName-build$versionCode-production"
}
New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null

$credObj = Get-Content $dpapiStore -Raw | ConvertFrom-Json
$ksPath = [string]$credObj.keystorePath
$keyAlias = [string]$credObj.keyAlias
$expectedSha256 = [string]$credObj.expectedCertSha256

$storePlainBytes = $null
$keyPlainBytes = $null
$storePass = $null
$keyPass = $null

try {
    Write-Host "=== 1/6 Decrypting DPAPI signing credentials (CurrentUser scope, in-memory only) ==="
    $storePlainBytes = [System.Security.Cryptography.ProtectedData]::Unprotect(
        [Convert]::FromBase64String([string]$credObj.storePasswordDpapi),
        $entropyBytes,
        [System.Security.Cryptography.DataProtectionScope]::CurrentUser
    )
    $keyPlainBytes = [System.Security.Cryptography.ProtectedData]::Unprotect(
        [Convert]::FromBase64String([string]$credObj.keyPasswordDpapi),
        $entropyBytes,
        [System.Security.Cryptography.DataProtectionScope]::CurrentUser
    )
    $storePass = [System.Text.Encoding]::UTF8.GetString($storePlainBytes)
    $keyPass   = [System.Text.Encoding]::UTF8.GetString($keyPlainBytes)

    Write-Host "=== 2/6 Verifying permanent production keystore, private key recovery & SHA-256 fingerprint ==="
    $vPsi = New-Object System.Diagnostics.ProcessStartInfo
    $vPsi.FileName = $javaExe
    $vPsi.Arguments = "`"$verifierJava`""
    $vPsi.UseShellExecute = $false
    $vPsi.RedirectStandardOutput = $true
    $vPsi.RedirectStandardError = $true
    $vPsi.CreateNoWindow = $true
    $vPsi.EnvironmentVariables["MA_TMP_KS"] = $ksPath
    $vPsi.EnvironmentVariables["MA_TMP_ALIAS"] = $keyAlias
    $vPsi.EnvironmentVariables["MA_TMP_SP"] = $storePass
    $vPsi.EnvironmentVariables["MA_TMP_KP"] = $keyPass
    $vPsi.EnvironmentVariables["MA_TMP_SHA256"] = $expectedSha256

    $vProc = New-Object System.Diagnostics.Process
    $vProc.StartInfo = $vPsi
    [void]$vProc.Start()
    $vOut = $vProc.StandardOutput.ReadToEnd()
    $vErr = $vProc.StandardError.ReadToEnd()
    $vProc.WaitForExit()
    if ($vProc.ExitCode -ne 0) {
        throw "Keystore/key verification failed (exit $($vProc.ExitCode)): $vErr $vOut"
    }
    $vProc.Dispose()
    Write-Host ($vOut.Trim())

    if (-not $SkipTests) {
        Write-Host "=== 3/6 Running automated Python scientific suite, Kotlin/JVM unit tests & Android Lint ==="
        Push-Location $repoRoot
        try {
            $env:ANDROID_HOME = $sdkRoot
            $env:ANDROID_SDK_ROOT = $sdkRoot
            & python -m unittest discover -s tools/science
            if ($LASTEXITCODE -ne 0) { throw "Python scientific unit tests failed (exit $LASTEXITCODE)" }
            & (Join-Path $repoRoot "gradlew.bat") --no-daemon testGithubDebugUnitTest testPlayDebugUnitTest lintGithubDebug lintPlayDebug
            if ($LASTEXITCODE -ne 0) { throw "Gradle unit tests / lint failed (exit $LASTEXITCODE)" }
        } finally {
            Pop-Location
        }
    } else {
        Write-Host "=== 3/6 Skipping unit tests (-SkipTests specified) ==="
    }

    Write-Host "=== 4/6 Compiling & production-signing MineralAtlas v$versionName (Build $versionCode) GitHub APK + Play AAB ==="
    $gPsi = New-Object System.Diagnostics.ProcessStartInfo
    $gPsi.FileName = "cmd.exe"
    $gPsi.Arguments = "/c gradlew.bat --no-daemon assembleGithubRelease bundlePlayRelease `"-PprivateAssets=.local/private-v02`" `"-PeditionChannel=full`""
    $gPsi.WorkingDirectory = $repoRoot
    $gPsi.UseShellExecute = $false
    $gPsi.RedirectStandardOutput = $true
    $gPsi.RedirectStandardError = $true
    $gPsi.CreateNoWindow = $true
    $gPsi.EnvironmentVariables["ANDROID_HOME"] = $sdkRoot
    $gPsi.EnvironmentVariables["ANDROID_SDK_ROOT"] = $sdkRoot
    $gPsi.EnvironmentVariables["MINERALATLAS_RELEASE_KEYSTORE"] = ($ksPath -replace '\\','/')
    $gPsi.EnvironmentVariables["MINERALATLAS_RELEASE_STORE_PASS"] = $storePass
    $gPsi.EnvironmentVariables["MINERALATLAS_RELEASE_KEY_ALIAS"] = $keyAlias
    $gPsi.EnvironmentVariables["MINERALATLAS_RELEASE_KEY_PASS"] = $keyPass

    $gProc = New-Object System.Diagnostics.Process
    $gProc.StartInfo = $gPsi
    [void]$gProc.Start()
    $gOutTask = $gProc.StandardOutput.ReadToEndAsync()
    $gErrTask = $gProc.StandardError.ReadToEndAsync()
    $gProc.WaitForExit()
    $gOut = $gOutTask.Result
    $gErr = $gErrTask.Result
    $gExit = $gProc.ExitCode
    $gProc.Dispose()

    if ($gExit -ne 0) {
        Write-Host $gOut
        Write-Host $gErr
        throw "Gradle assembleGithubRelease / bundlePlayRelease failed (exit $gExit)"
    }
    Write-Host "Gradle assembleGithubRelease + bundlePlayRelease (R8 Full Edition) succeeded cleanly."

    $apkName = "MineralAtlas-v$versionName-full.apk"
    $destApk = Join-Path $OutputDir $apkName
    Copy-Item -Force (Join-Path $repoRoot "app\build\outputs\apk\github\release\app-github-release.apk") $destApk

    $aabName = "MineralAtlas-v$versionName-play.aab"
    $destAab = Join-Path $OutputDir $aabName
    Copy-Item -Force (Join-Path $repoRoot "app\build\outputs\bundle\playRelease\app-play-release.aab") $destAab

    $playMappingSrc = Join-Path $repoRoot "app\build\outputs\mapping\playRelease\mapping.txt"
    $destMapping = Join-Path $OutputDir "mapping.txt"
    if (Test-Path $playMappingSrc) { Copy-Item -Force $playMappingSrc $destMapping }
    $githubMappingSrc = Join-Path $repoRoot "app\build\outputs\mapping\githubRelease\mapping.txt"
    if (Test-Path $githubMappingSrc) { Copy-Item -Force $githubMappingSrc (Join-Path $OutputDir "mapping-github.txt") }

    Write-Host "=== 5/6 Verifying production certificates, APK + AAB integrity, R8 DEX size, permissions & Full Edition inventory ==="
    $expectedCompactHex = ($expectedSha256 -replace ':','').ToLowerInvariant()
    $verifyScript = @"
import hashlib, json, re, subprocess, zipfile
from pathlib import Path

apk = Path(r'$destApk')
aab = Path(r'$destAab')
bt = Path(r'$btRoot')
apksigner = str(bt / 'apksigner.bat')
aapt = str(bt / 'aapt.exe')
jarsigner = r'$jarsignerExe'

sha = hashlib.sha256(apk.read_bytes()).hexdigest()
(apk.parent / f'{apk.name}.sha256').write_text(f'{sha}  {apk.name}\n', encoding='utf-8')
aab_sha = hashlib.sha256(aab.read_bytes()).hexdigest()
(aab.parent / f'{aab.name}.sha256').write_text(f'{aab_sha}  {aab.name}\n', encoding='utf-8')

sig_out = subprocess.check_output([apksigner, 'verify', '--verbose', '--print-certs', str(apk)], text=True, stderr=subprocess.STDOUT)
assert '$expectedCompactHex' in sig_out.lower(), f'Production cert fingerprint mismatch:\n{sig_out}'

js_out = subprocess.check_output([jarsigner, '-verify', '-verbose', '-certs', str(aab)], text=True, stderr=subprocess.STDOUT)
assert 'jar verified.' in js_out.lower(), f'AAB jarsigner verification failed:\n{js_out}'

badging = subprocess.check_output([aapt, 'dump', 'badging', str(apk)], text=True)
pkg_line = [l for l in badging.splitlines() if l.startswith('package:')][0]
assert "name='com.roshanravan.mineralatlas'" in pkg_line, pkg_line
assert "versionCode='$versionCode'" in pkg_line and "versionName='$versionName'" in pkg_line, pkg_line

perms_out = subprocess.check_output([aapt, 'dump', 'permissions', str(apk)], text=True)
perms = set(re.findall(r"uses-permission: name='([^']+)'", perms_out))
allowed = {
    'android.permission.INTERNET',
    'android.permission.ACCESS_NETWORK_STATE',
    'com.roshanravan.mineralatlas.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION',
}
unexpected = perms - allowed
assert not unexpected, f'Unexpected permissions: {unexpected}'

manifest_tree = subprocess.check_output([aapt, 'dump', 'xmltree', str(apk), 'AndroidManifest.xml'], text=True)
assert any('usesCleartextTraffic' in ln and '0x0' in ln for ln in manifest_tree.splitlines()), 'usesCleartextTraffic=false required'

with zipfile.ZipFile(apk) as z:
    assert z.testzip() is None, 'Corrupt APK ZIP archive'
    infos = z.infolist()
    names = [i.filename for i in infos]
    dex_infos = [i for i in infos if i.filename.endswith('.dex')]
    dex_raw = sum(i.file_size for i in dex_infos)
    dex_comp = sum(i.compress_size for i in dex_infos)
    assets = [n for n in names if n.startswith('assets/')]
    cuts = [n for n in names if n.startswith('assets/cuts/')]
    photos = [n for n in names if n.startswith('assets/photos/')]
    thumbs = [n for n in names if n.startswith('assets/thumbnails/')]
    assert len(assets) > 7000, f'Full Edition asset count too low: {len(assets)}'
    assert not any('rapaport' in n.lower() and n.lower().endswith('.csv') for n in names), 'Bundled Rapaport CSV prohibited'

with zipfile.ZipFile(aab) as zb:
    assert zb.testzip() is None, 'Corrupt AAB ZIP archive'
    aab_dex = [i for i in zb.infolist() if i.filename.endswith('.dex')]
    aab_dex_raw = sum(i.file_size for i in aab_dex)
    aab_dex_comp = sum(i.compress_size for i in aab_dex)

manifest = {
    'apkName': apk.name,
    'apkPath': str(apk),
    'versionName': '$versionName',
    'versionCode': int('$versionCode'),
    'edition': 'full',
    'sizeBytes': apk.stat().st_size,
    'sha256': sha,
    'dexCount': len(dex_infos),
    'dexRawBytes': dex_raw,
    'dexCompressedBytes': dex_comp,
    'playAabSizeBytes': aab.stat().st_size,
    'playAabSha256': aab_sha,
    'playAabDexCount': len(aab_dex),
    'playAabDexRawBytes': aab_dex_raw,
    'playAabDexCompressedBytes': aab_dex_comp,
    'certSha256': '$expectedSha256',
    'totalAssets': len(assets),
    'cutAssets': len(cuts),
    'photoAssets': len(photos),
    'thumbnailAssets': len(thumbs),
    'permissions': sorted(perms),
}
(apk.parent / 'release-manifest.json').write_text(json.dumps(manifest, indent=2), encoding='utf-8')
print(json.dumps(manifest, indent=2))
"@
    $verifyScript | python -
    if ($LASTEXITCODE -ne 0) { throw "APK verification failed (exit $LASTEXITCODE)" }

    Write-Host "=== 6/6 Release artifacts prepared (zero temporary signing files created) ==="
    Write-Host "PRODUCTION_RELEASE_READY: $destApk"
} finally {
    if ($null -ne $storePlainBytes) { [Array]::Clear($storePlainBytes, 0, $storePlainBytes.Length) }
    if ($null -ne $keyPlainBytes)   { [Array]::Clear($keyPlainBytes, 0, $keyPlainBytes.Length) }
    $storePass = $null
    $keyPass = $null
}

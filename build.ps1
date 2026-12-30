# © Murr · https://github.com/vtstv
#requires -Version 5.1
param(
    [string]$Sdk = $env:ANDROID_HOME,
    [string]$KeyStore,
    [string]$KeyAlias,
    [string]$ReleaseKeyDirectory,
    [switch]$Release,
    [switch]$SkipPrune
)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Get-ReleaseDirectory {
    param([Parameter(Mandatory)][string]$Version)
    if ($Version -notmatch '^\d+(\.\d+){1,3}$') { throw 'Invalid version.' }
    $root = Join-Path $PSScriptRoot 'release'
    $destination = Join-Path $root $Version
    foreach ($path in @($root, $destination)) {
        if (!(Test-Path -LiteralPath $path)) {
            New-Item -ItemType Directory -Path $path -ErrorAction Stop | Out-Null
        }
        $folder = Get-Item -LiteralPath $path -Force
        if (!$folder.PSIsContainer -or ($folder.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
            throw 'Release output must be a regular directory.'
        }
    }
    return $destination
}

function Remove-OldReleases {
    param([Parameter(Mandatory)][string]$Version)
    $current = Get-ReleaseDirectory $Version
    $root = Split-Path -Parent $current
    $versions = @(Get-ChildItem -LiteralPath $root -Directory -Force | Where-Object {
        $_.Name -match '^\d+(\.\d+){1,3}$' -and
        !($_.Attributes -band [IO.FileAttributes]::ReparsePoint) -and
        (Test-Path -LiteralPath (Join-Path $_.FullName "VoiceInputBridge-$($_.Name).apk") -PathType Leaf)
    } | Sort-Object -Property { [version]$_.Name } -Descending)
    if ($versions.Count -le 3) { return }
    if ($current -notin $versions[0..2].FullName) {
        Write-Warning 'Building an older version. Skipping release cleanup.'
        return
    }
    foreach ($dir in ($versions | Select-Object -Skip 3)) {
        $path = (Resolve-Path -LiteralPath $dir.FullName).ProviderPath
        if ((Split-Path -Parent $path) -ne $root -or $path -ne (Join-Path $root $dir.Name)) {
            throw 'Invalid release directory.'
        }
        $base = "VoiceInputBridge-$($dir.Name)"
        $allowed = @("$base.apk", "$base.apk.sha256", "$base-source.zip", "$base-source.zip.sha256",
            'SHA256SUMS',
            'VoiceInputBridge-Setup-Linux', 'VoiceInputBridge-Setup-Linux.sha256',
            'VoiceInputBridge-Setup-Windows.exe', 'VoiceInputBridge-Setup-Windows.exe.sha256')
        $files = @(Get-ChildItem -LiteralPath $path -Force)
        if ($files | Where-Object {
            $_.PSIsContainer -or ($_.Attributes -band [IO.FileAttributes]::ReparsePoint) -or
            $_.Name -notin $allowed -or $_.DirectoryName -ne $path
        }) {
            Write-Warning "Keeping $($dir.Name) because it contains additional files or links."
            continue
        }
        foreach ($file in $files) { Remove-Item -LiteralPath $file.FullName -ErrorAction Stop }
        [IO.Directory]::Delete($path, $false)
        Write-Host "Removed old release $($dir.Name)"
    }
}

function Remove-OldGitHubReleases {
    param([int]$Keep = 3)
    $gh = Get-Command gh -ErrorAction SilentlyContinue
    if (!$gh) {
        Write-Warning 'gh CLI not found. Skipping GitHub release pruning.'
        return
    }
    $raw = & $gh.Source release list --limit 100 --json tagName 2>$null
    if ($LASTEXITCODE -ne 0 -or !$raw) {
        Write-Warning 'Could not list GitHub releases. Skipping GitHub release pruning.'
        return
    }
    $parsed = ($raw -join "`n") | ConvertFrom-Json
    $releases = @($parsed | Where-Object {
        $_.tagName -match '^v\d+(\.\d+){1,3}$'
    } | Sort-Object -Property { [version]($_.tagName.Substring(1)) } -Descending)
    if ($releases.Count -le $Keep) { return }
    foreach ($rel in ($releases | Select-Object -Skip $Keep)) {
        & $gh.Source release delete $rel.tagName --yes --cleanup-tag
        if ($LASTEXITCODE -eq 0) {
            Write-Host "Removed old GitHub release $($rel.tagName)"
        } else {
            Write-Warning "Failed to remove old GitHub release $($rel.tagName)"
        }
    }
}

if ($Release) {
    if ($env:OS -ne 'Windows_NT' -or $KeyStore -or $KeyAlias) { throw 'Use -Release on Windows without custom key parameters.' }
    $secrets = Join-Path (Split-Path $PSScriptRoot) '.secrets/VoiceInputBridge'
    if ($ReleaseKeyDirectory) { $secrets = (Resolve-Path -LiteralPath $ReleaseKeyDirectory).Path }
    $KeyStore = Join-Path $secrets 'release.p12'
    $KeyAlias = 'voiceinputbridge'
    $credential = Join-Path $secrets 'password.dpapi'
    if (!(Test-Path -LiteralPath $KeyStore -PathType Leaf) -or !(Test-Path -LiteralPath $credential -PathType Leaf)) {
        throw 'Missing release credentials. Restore the original key from backup. No debug fallback.'
    }
    $expectedSigner = '667e96c2e15e69674f06acef44c16c208f9048341535cabe3a09b4c0b51fd523'
}
if (!$Sdk) { $Sdk = $env:ANDROID_SDK_ROOT }
if (!$Sdk -and (Test-Path ./sdk/android-34/android.jar)) { $Sdk = './sdk' }
if (!$Sdk) { throw 'Set ANDROID_HOME or pass -Sdk.' }
$Sdk = (Resolve-Path $Sdk).Path
$tools = "$Sdk/build-tools/34.0.0"
$android = "$Sdk/platforms/android-34/android.jar"
if (!(Test-Path $android)) { $android = "$Sdk/android-34/android.jar" }
if (!(Test-Path $tools)) { $tools = "$Sdk/android-14" }
if (!(Test-Path $android) -or !(Test-Path "$tools/d8.bat")) {
    throw 'Install Android SDK Platform 34 and Build Tools 34.0.0.'
}
if ($env:JAVA_HOME) { $env:Path = "$env:JAVA_HOME\bin;$env:Path" }
function Invoke-BuildTool([string]$Tool, [string[]]$Arguments) {
    & $Tool @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Tool failed ($LASTEXITCODE)." }
}
function Invoke-AndroidBuild {
    param([string]$work)
    New-Item -ItemType Directory -Path "$work/classes","$work/test" | Out-Null
    # Generate the TV launcher tile from the application label.
    Add-Type -AssemblyName System.Drawing
    $label = ([xml](Get-Content src/main/AndroidManifest.xml -Raw)).manifest.application.GetAttribute('label','http://schemas.android.com/apk/res/android')
    Copy-Item src/main/res "$work/res" -Recurse
    $tile = [Drawing.Bitmap]::new(320,180)
    $canvas = [Drawing.Graphics]::FromImage($tile)
    $bg = [Drawing.Drawing2D.LinearGradientBrush]::new([Drawing.Point]::new(0,0),[Drawing.Point]::new(320,180),[Drawing.Color]::FromArgb(14,32,55),[Drawing.Color]::FromArgb(11,69,79))
    $mint = [Drawing.Pen]::new([Drawing.Color]::FromArgb(98,229,191),9)
    $font = [Drawing.Font]::new('Segoe UI',30,[Drawing.FontStyle]::Bold,[Drawing.GraphicsUnit]::Pixel)
    try {
        $canvas.SmoothingMode = 'AntiAlias'
        $canvas.TextRenderingHint = 'AntiAliasGridFit'
        $canvas.FillRectangle($bg,0,0,320,180)
        $mint.StartCap = $mint.EndCap = 'Round'
        $bars = 9,23,15,32,13,22,8
        for ($i=0; $i -lt $bars.Count; $i++) {
            $x = 112 + 16*$i
            $canvas.DrawLine($mint,$x,(62-$bars[$i]),$x,(62+$bars[$i]))
        }
        $width = $canvas.MeasureString($label,$font).Width
        $canvas.DrawString($label,$font,[Drawing.Brushes]::White,((320-$width)/2),113)
        $tile.Save("$PWD/$work/res/drawable-xhdpi/banner.png",[Drawing.Imaging.ImageFormat]::Png)
    } finally {
        $font.Dispose()
        $mint.Dispose()
        $bg.Dispose()
        $canvas.Dispose()
        $tile.Dispose()
    }
    Invoke-BuildTool "$tools/aapt2.exe" @('compile','--dir',"$work/res",'-o',"$work/res.zip")
    Invoke-BuildTool "$tools/aapt2.exe" @('link','--java',"$work/generated",'-I',$android,'--manifest','src/main/AndroidManifest.xml','-o',"$work/base.apk","$work/res.zip")
    $src = (Get-ChildItem src/main/java -Recurse -Filter *.java).FullName
    $src = @($src) + (Get-ChildItem "$work/generated" -Recurse -Filter R.java).FullName
    $tests = (Get-ChildItem src/test/java -Recurse -Filter *.java).FullName
    $flags = @('-encoding','UTF-8','--release','8','-classpath')
    Invoke-BuildTool javac ($flags + @($android,'-d',"$work/classes") + $src)
    Invoke-BuildTool javac ($flags + @("$work/classes;$android",'-d',"$work/test") + $tests)
    Invoke-BuildTool java @('-cp',"$work/test;$work/classes;$android",'com.vtstv.voiceinputbridge.cloud.WavTest')
    Invoke-BuildTool java @('-cp',"$work/test;$work/classes;$android",'com.vtstv.voiceinputbridge.cloud.LanguageTest')
    Invoke-BuildTool java @('-cp',"$work/test;$work/classes;$android",'com.vtstv.voiceinputbridge.cloud.ModelsTest')
    Invoke-BuildTool java @('-cp',"$work/test;$work/classes;$android",'com.vtstv.voiceinputbridge.accessibility.PendingTextTest')
    Invoke-BuildTool java @('-cp',"$work/test;$work/classes;$android",'com.vtstv.voiceinputbridge.accessibility.FieldPolicyTest')
    Invoke-BuildTool java @('-cp',"$work/test;$work/classes;$android",'com.vtstv.voiceinputbridge.update.UpdatePolicyTest')
    Invoke-BuildTool java @('-cp',"$work/test;$work/classes;$android",'com.vtstv.voiceinputbridge.audio.MicTimingTest')
    Invoke-BuildTool java @('-cp',"$work/test;$work/classes;$android",'com.vtstv.voiceinputbridge.accessibility.RemoteModeTest')
    Invoke-BuildTool java @('-cp',"$work/test;$work/classes;$android",'com.vtstv.voiceinputbridge.accessibility.QuickSearchPolicyTest')

    $classes = (Get-ChildItem "$work/classes" -Recurse -Filter *.class).FullName
    Invoke-BuildTool "$tools/d8.bat" (@('--min-api','30','--lib',$android,'--output',$work) + $classes)
    Push-Location $work
    try { Invoke-BuildTool "$tools/aapt.exe" @('add','base.apk','classes.dex') }
    finally { Pop-Location }
    Invoke-BuildTool "$tools/zipalign.exe" @('-f','4',"$work/base.apk","$work/aligned.apk")

    $apk = "$work/signed.apk"
    $secret = $null
    $debugSigning = !$KeyStore
    if (($debugSigning -or $Release) -and (Test-Path Env:VIB_LOCAL_SIGNING_PASS)) {
        throw 'Signing environment variable already set.'
    }
    try {
        $password = @()
        if ($debugSigning) {
            $KeyStore = 'build/debug.p12'
            $KeyAlias = 'debug'
            $credential = 'build/debug.dpapi'
            if (!(Test-Path $KeyStore) -and !(Test-Path $credential)) {
                $bytes = New-Object byte[] 36
                $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
                try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
                $secret = ConvertTo-SecureString ([Convert]::ToBase64String($bytes)) -AsPlainText -Force
                $secret | ConvertFrom-SecureString | Set-Content $credential -Encoding ascii
            }
        }
        if (!$KeyAlias) { throw 'Specify -KeyAlias with -KeyStore.' }
        if ($Release -or $debugSigning) {
            $password = @('--ks-pass','env:VIB_LOCAL_SIGNING_PASS')
            $secret = (Get-Content -LiteralPath $credential -Raw).Trim() | ConvertTo-SecureString
            $env:VIB_LOCAL_SIGNING_PASS = [Net.NetworkCredential]::new('', $secret).Password
            if ($debugSigning -and !(Test-Path $KeyStore)) {
                Invoke-BuildTool keytool @('-genkeypair','-alias',$KeyAlias,'-keystore',$KeyStore,
                    '-storetype','PKCS12','-storepass:env','VIB_LOCAL_SIGNING_PASS',
                    '-keyalg','RSA','-validity','3650','-dname','CN=VoiceInputBridge Debug')
            }
        }
        Invoke-BuildTool "$tools/apksigner.bat" (@('sign','--ks',$KeyStore,'--ks-key-alias',$KeyAlias) +
            $password + @('--out',$apk,"$work/aligned.apk"))
    } finally {
        if ($secret) {
            Remove-Item Env:VIB_LOCAL_SIGNING_PASS -ErrorAction SilentlyContinue
            $secret.Dispose()
        }
    }
    $verification = & "$tools/apksigner.bat" verify --print-certs $apk
    if ($LASTEXITCODE) { throw 'Invalid APK signature.' }
    if ($Release -and ($verification -notcontains "Signer #1 certificate SHA-256 digest: $expectedSigner" -or
        ($verification -match '^Signer #\d+ certificate SHA-256 digest:').Count -ne 1)) {
        throw 'Unexpected release signer. No release published.'
    }
    Invoke-BuildTool "$tools/zipalign.exe" @('-c','4',$apk)
    Invoke-BuildTool "$tools/aapt2.exe" @('dump','permissions',$apk)
    $destination = 'build/VoiceInputBridge.apk'
    if ($Release) {
        $manifest = ([xml](Get-Content src/main/AndroidManifest.xml -Raw)).manifest
        $version = $manifest.GetAttribute('versionName','http://schemas.android.com/apk/res/android')
        if ($manifest.package -ne 'com.vtstv.voiceinputbridge' -or $version -notmatch '^\d+(\.\d+){1,3}$') {
            throw 'Check application ID and version before release.'
        }
        Get-ReleaseDirectory $version | Out-Null
        $destination = "release/$version/VoiceInputBridge-$version.apk"
    }
    $signedHash = (Get-FileHash $apk -Algorithm SHA256).Hash
    Copy-Item -LiteralPath $apk -Destination $destination -Force
    $apk = $destination
    $hash = (Get-FileHash $apk -Algorithm SHA256).Hash.ToLowerInvariant()
    "$hash  $(Split-Path $apk -Leaf)" | Set-Content "$apk.sha256" -Encoding ascii
    if ($Release -and $signedHash -ne $hash) {
        throw 'Release checksum mismatch.'
    }
    Write-Host "Verified $apk ($hash)"
    if ($Release -and !$SkipPrune) {
        Remove-OldReleases $version
        Remove-OldGitHubReleases -Keep 3
    }
}

$work = "build/$([guid]::NewGuid().ToString('N'))"
$expected = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot $work))
if (Test-Path -LiteralPath $expected) { throw 'Build directory already exists.' }
try {
    Invoke-AndroidBuild -work $work
} finally {
    if (Test-Path -LiteralPath $expected -PathType Container) {
        $dir = Get-Item -LiteralPath $expected
        if ($dir.FullName -eq $expected -and $dir.Name -match '^[0-9a-f]{32}$' -and
            !$dir.LinkType -and !$dir.Parent.LinkType -and
            !(Get-ChildItem -LiteralPath $expected -Recurse -Force -Attributes ReparsePoint)) {
            Remove-Item -LiteralPath $expected -Recurse -Force
        }
    }
}

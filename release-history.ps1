# © Murr · https://github.com/vtstv
# Keep the latest three signed version directories. Never follow links or delete unknown files.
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

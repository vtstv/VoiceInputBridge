# © Murr · https://github.com/vtstv
#requires -Version 5.1
param([Parameter(Mandatory)][string]$Destination)
$ErrorActionPreference = 'Stop'
$directory = Join-Path (Split-Path $PSScriptRoot) '.secrets/VoiceInputBridge'
$target = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Destination)
if ($target.StartsWith("$PSScriptRoot\",[StringComparison]::OrdinalIgnoreCase) -or
    (Test-Path -LiteralPath $target) -or $target -notlike '*.p12') {
    throw 'Choose a new .p12 file outside the repository on a secure backup drive.'
}
if (Test-Path Env:VIB_LOCAL_SIGNING_PASS) { throw 'Signing environment variable already set.' }
$secret = (Get-Content -LiteralPath "$directory/password.dpapi" -Raw).Trim() | ConvertTo-SecureString
try {
    $env:VIB_LOCAL_SIGNING_PASS = [Net.NetworkCredential]::new('', $secret).Password
    & "$env:JAVA_HOME/bin/keytool.exe" -importkeystore -srckeystore "$directory/release.p12" -srcstoretype PKCS12 -srcstorepass:env VIB_LOCAL_SIGNING_PASS -srcalias voiceinputbridge -destkeystore $target -deststoretype PKCS12
    if ($LASTEXITCODE -or !(Test-Path -LiteralPath $target)) { throw 'Backup failed.' }
} finally {
    Remove-Item Env:VIB_LOCAL_SIGNING_PASS -ErrorAction SilentlyContinue
    $secret.Dispose()
}
Write-Host 'Verify the backup by entering the new password again.'
& "$env:JAVA_HOME/bin/keytool.exe" -list -keystore $target -alias voiceinputbridge
if ($LASTEXITCODE) { throw 'Backup verification failed.' }

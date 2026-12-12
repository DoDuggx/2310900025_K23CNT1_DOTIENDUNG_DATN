[CmdletBinding()]
param([string]$ProjectRoot)

$ErrorActionPreference = 'Stop'
if (!$ProjectRoot) { $ProjectRoot = Split-Path -Parent $PSScriptRoot }
$destination = Join-Path $ProjectRoot '.local'
try {
    New-Item -ItemType Directory -Path $destination -Force | Out-Null
    $secret = Read-Host 'Paste the existing SePay TEST MODE webhook HMAC Secret Key (hidden)' -AsSecureString
    try {
        if ($secret.Length -lt 1 -or $secret.Length -gt 500) { throw 'Invalid webhook key length.' }
        $path = Join-Path $destination 'sepay.dpapi.json'
        @{ WebhookSecret = ($secret | ConvertFrom-SecureString) } | ConvertTo-Json -Compress |
            Set-Content -LiteralPath $path -Encoding UTF8
        Write-Host 'Saved for the current Windows account using DPAPI.'
    } finally {
        $secret.Dispose()
    }
} catch {
    Write-Host 'Could not save the SePay Test Mode webhook key.'
} finally {
    [void](Read-Host 'Press Enter to close this window')
}

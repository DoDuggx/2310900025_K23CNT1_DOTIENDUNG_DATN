param([string]$ProjectRoot = (Split-Path -Parent $PSScriptRoot))

$ErrorActionPreference = 'Stop'
try {
    $local = Join-Path $ProjectRoot '.local'
    if (!(Test-Path -LiteralPath $local -PathType Container)) {
        New-Item -Path $local -ItemType Directory | Out-Null
    }
    $path = Join-Path $local 'gemini.dpapi.json'
    $key = Read-Host 'Paste the NovaMart Gemini API key (hidden), then press Enter' -AsSecureString
    try {
        if ($key.Length -lt 20) {
            throw 'No valid key was entered. Local configuration was not changed.'
        }
        $saved = @{ ApiKey = ($key | ConvertFrom-SecureString); Model = $null }
        $saved | ConvertTo-Json -Compress | Set-Content -LiteralPath $path -Encoding UTF8
    } finally {
        $key.Dispose()
    }
    Write-Host 'Gemini key saved with Windows DPAPI for the current Windows user.'
} catch {
    Write-Host 'Could not save the Gemini key. Check the local folder permissions or reopen the prompt.'
} finally {
    [void](Read-Host 'Press Enter to close this window')
}

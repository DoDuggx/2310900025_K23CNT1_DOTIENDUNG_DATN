[CmdletBinding()]
param([switch]$Verify, [switch]$NoBrowser)

$ErrorActionPreference = 'Stop'
$workspace = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $workspace 'Backend/NovaMart_Backend'
$listener = @(Get-NetTCPConnection -LocalPort 56519 -State Listen)
if ($listener.Count -ne 1 -or $listener[0].LocalAddress -ne '127.0.0.1') {
    throw 'Start the isolated NovaMart QA MySQL listener on loopback port 56519 first.'
}
$owner = Get-CimInstance Win32_Process -Filter "ProcessId=$($listener[0].OwningProcess)"
if ($owner.Name -ne 'mysqld.exe' -or $owner.CommandLine -notmatch 'NovaMart-Week8-20261210[/\\]qa[/\\]data') {
    throw 'Port 56519 is not owned by the NovaMart QA database.'
}

if ($Verify) {
    $vars = 'NOVAMART_TEST_DB_PASSWORD','SPRING_DATASOURCE_URL','SPRING_DATASOURCE_USERNAME','SPRING_DATASOURCE_PASSWORD'
} else {
    $vars = 'SEPAY_TEST_ENABLED','SPRING_DATASOURCE_URL','SPRING_DATASOURCE_USERNAME','SPRING_DATASOURCE_PASSWORD'
}
$previous = @{}
foreach ($var in $vars) { $previous[$var] = [Environment]::GetEnvironmentVariable($var, 'Process') }
$local = Get-Content -Raw -LiteralPath (Join-Path $backend '.local/mysql.dpapi.json') | ConvertFrom-Json
$password = ConvertTo-SecureString $local.DatabasePassword
try {
    $clearPassword = [Net.NetworkCredential]::new('', $password).Password
    $schema = if ($Verify) { 'novamart_test_sepay' } else { 'novamart_week8_sepay' }
    $env:SPRING_DATASOURCE_URL = "jdbc:mysql://127.0.0.1:56519/$schema"
    $env:SPRING_DATASOURCE_USERNAME = $local.User
    $env:SPRING_DATASOURCE_PASSWORD = $clearPassword
    if ($Verify) {
        $env:NOVAMART_TEST_DB_PASSWORD = $clearPassword
        & (Join-Path $backend 'scripts/Start-NovaMart.ps1') -ProjectRoot $backend -Verify `
            -TestDbUrl $env:SPRING_DATASOURCE_URL -TestDbUser $local.User
    } else {
        $env:SEPAY_TEST_ENABLED = 'true'
        & (Join-Path $workspace 'Start-All.ps1') -BackendPort 8089 -FrontendPort 5181 -MySqlPort 56519 -NoBrowser:$NoBrowser
    }
} finally {
    $clearPassword = $null
    $password.Dispose()
    foreach ($var in $vars) { [Environment]::SetEnvironmentVariable($var, $previous[$var], 'Process') }
}

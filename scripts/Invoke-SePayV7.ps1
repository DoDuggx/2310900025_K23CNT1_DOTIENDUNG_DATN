[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidateSet('Main','Rehearsal')][string]$Target,
    [switch]$Apply,
    [string]$BackupFile
)

$ErrorActionPreference = 'Stop'
$workspace = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $workspace 'Backend/NovaMart_Backend'
$local = Join-Path $backend '.local'
if ($Target -eq 'Main') {
    $dbUrl = 'jdbc:mysql://127.0.0.1:3306/novamart_db'
    $cfg = Get-Content -Raw -LiteralPath (Join-Path $local 'mysql.dpapi.json') | ConvertFrom-Json
    $dbUser = $cfg.User
    $encryptedPassword = $cfg.DatabasePassword
    if ($Apply) {
        if (!$BackupFile -or [IO.Path]::GetFileName($BackupFile) -cne 'novamart_db_v5_full.sql' -or
            !(Test-Path -LiteralPath $BackupFile -PathType Leaf) -or
            !(Test-Path -LiteralPath "$BackupFile.sha256" -PathType Leaf) -or
            (Get-FileHash -LiteralPath $BackupFile).Hash -cne (Get-Content -Raw -LiteralPath "$BackupFile.sha256").Trim()) {
            throw 'Applying to MySQL80 requires the verified complete V5 backup and matching SHA-256 file.'
        }
        if (Get-NetTCPConnection -State Listen -LocalPort 8080,5173 -ErrorAction SilentlyContinue) {
            throw 'Stop the current main web processes before applying V7.'
        }
    }
} else {
    $qaFile = Join-Path $local 'rehearsal-mysql.dpapi.json'
    $cfg = Get-Content -Raw -LiteralPath $qaFile | ConvertFrom-Json
    if ($cfg.Port -ne 56519) { throw 'Wrong MySQL QA configuration.' }
    $l = @(Get-NetTCPConnection -LocalPort 56519 -State Listen)
    if ($l.Count -ne 1 -or $l[0].LocalAddress -ne '127.0.0.1') { throw 'Isolated MySQL QA is unavailable.' }
    $owner = Get-CimInstance Win32_Process -Filter "ProcessId=$($l[0].OwningProcess)"
    if ($owner.Name -ne 'mysqld.exe' -or $owner.CommandLine -notmatch 'NovaMart-Week8-20261210[/\\]qa[/\\]data') {
        throw 'Unexpected MySQL QA process.'
    }
    $dbUrl = 'jdbc:mysql://127.0.0.1:56519/novamart_release_rehearsal'
    $dbUser = 'root'
    $encryptedPassword = $cfg.Password
}

$nameList = 'NOVAMART_RELEASE_DB_URL','NOVAMART_RELEASE_DB_USER','NOVAMART_RELEASE_DB_PASSWORD','NOVAMART_APPROVED_MAIN_V7'
$previous = @{}
foreach ($name in $nameList) { $previous[$name] = [Environment]::GetEnvironmentVariable($name,'Process') }
$password = ConvertTo-SecureString $encryptedPassword
try {
    $env:NOVAMART_RELEASE_DB_URL = $dbUrl
    $env:NOVAMART_RELEASE_DB_USER = $dbUser
    $env:NOVAMART_RELEASE_DB_PASSWORD = [Net.NetworkCredential]::new('', $password).Password
    $env:NOVAMART_APPROVED_MAIN_V7 = if ($Target -eq 'Main' -and $Apply) { 'true' } else { $null }
    $java = Join-Path $env:JAVA_HOME 'bin/java.exe'
    $jar = Join-Path $backend 'target/novamart-backend-0.1.0-SNAPSHOT.jar'
    $mode = if ($Apply) { 'apply' } else { 'plan' }
    & $java '-Dloader.main=vn.novamart.integration.sepay.SePayReleaseMigration' -cp $jar org.springframework.boot.loader.launch.PropertiesLauncher $mode
    if ($LASTEXITCODE -ne 0) { throw "SePay V7 command failed ($LASTEXITCODE)." }
} finally {
    $password.Dispose()
    foreach ($name in $nameList) { [Environment]::SetEnvironmentVariable($name,$previous[$name],'Process') }
}

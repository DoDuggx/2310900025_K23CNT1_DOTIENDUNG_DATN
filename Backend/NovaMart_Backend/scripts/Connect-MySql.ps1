param([string]$ProjectRoot = (Get-Location).Path)
$ErrorActionPreference = 'Stop'
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
$local = Join-Path $ProjectRoot '.local'
if (Test-Path (Join-Path $local 'mysql.dpapi.json')) {
    throw 'Local configuration already exists. Use Start-NovaMart.ps1.'
}

function Read-Secret([string]$Prompt) {
    $secure = Read-Host $Prompt -AsSecureString
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer) }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
        $secure.Dispose()
    }
}

function New-RandomSecret {
    $bytes = New-Object byte[] 32
    $generator = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $generator.GetBytes($bytes); [Convert]::ToBase64String($bytes) }
    finally { $generator.Dispose() }
}

function Invoke-NovaMysql([string]$Login, [string]$Password, [string]$Sql) {
    $info = New-Object Diagnostics.ProcessStartInfo
    $info.FileName = $mysql
    $info.Arguments = "--no-defaults --protocol=TCP -h 127.0.0.1 -P 3306 -u $Login --default-character-set=utf8mb4 --connect-timeout=5 --batch --skip-column-names"
    $info.UseShellExecute = $false
    $info.RedirectStandardInput = $true
    $info.RedirectStandardOutput = $true
    $info.RedirectStandardError = $true
    $info.EnvironmentVariables['MYSQL_PWD'] = $Password
    $process = [Diagnostics.Process]::Start($info)
    try {
        $output = $process.StandardOutput.ReadToEndAsync()
        $errors = $process.StandardError.ReadToEndAsync()
        $process.StandardInput.WriteLine($Sql)
        $process.StandardInput.Close()
        $process.WaitForExit()
        if ($process.ExitCode) {
            $code = [regex]::Match($errors.GetAwaiter().GetResult(), 'ERROR\s+\d+').Value
            throw "MySQL rejected this operation. $code"
        }
        $output.GetAwaiter().GetResult().Trim()
    } finally {
        $info.EnvironmentVariables.Remove('MYSQL_PWD')
        $process.Dispose()
    }
}

$rootPassword = Read-Secret 'Mat khau MySQL root (an khi go)'
try {
    $schema = Invoke-NovaMysql root $rootPassword "SELECT SCHEMA_NAME FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME='novamart_db';"
    $tables = Invoke-NovaMysql root $rootPassword "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA='novamart_db' ORDER BY TABLE_NAME;"
    if ($tables -and ($tables -split '\r?\n') -notcontains 'flyway_schema_history') {
        Write-Host $tables
        throw 'Existing tables need manual review before Flyway. No database changes were made.'
    }
    Write-Host ('Schema before provisioning: ' + $(if ($schema) { $schema } else { 'absent' }))
    Write-Host ('Tables before provisioning: ' + $(if ($tables) { ($tables -split '\r?\n') -join ', ' } else { 'empty' }))

    $account = Invoke-NovaMysql root $rootPassword "SELECT User FROM mysql.user WHERE User='novamart_app' AND Host='127.0.0.1';"
    if ($account) {
        $appPassword = Read-Secret 'Mat khau hien tai cua novamart_app (an khi go)'
    } else {
        $appPassword = New-RandomSecret
        $sql = @"
CREATE DATABASE IF NOT EXISTS novamart_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'novamart_app'@'127.0.0.1' IDENTIFIED BY '$appPassword';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES ON novamart_db.* TO 'novamart_app'@'127.0.0.1';
"@
        $null = Invoke-NovaMysql root $rootPassword $sql
    }
    $markers = Invoke-NovaMysql novamart_app $appPassword 'USE novamart_db; SELECT VERSION(), DATABASE(), @@port;'
    Write-Host ('MySQL application connection verified: ' + $markers)
} finally {
    $rootPassword = $null
    $sql = $null
}

function Read-DemoPassword([string]$Prompt) {
    do {
        $password = Read-Secret $Prompt
        $valid = $password.Length -ge 12 -and [Text.Encoding]::UTF8.GetByteCount($password) -le 72 -and $password.Trim().Length -gt 0
        if (!$valid) { Write-Host 'Can it nhat 12 ky tu va toi da 72 byte UTF-8.' }
    } until ($valid)
    $password
}

$admin = Read-DemoPassword 'Tao mat khau demo cho admin@novamart.example (an khi go)'
do {
    $customer = Read-DemoPassword 'Tao mat khau demo cho customer1@novamart.example (an khi go)'
    if ($customer -ceq $admin) { Write-Host 'Dung mat khau rieng cho hai tai khoan.' }
} until ($customer -cne $admin)

function Protect-Local([string]$Value) {
    ConvertFrom-SecureString (ConvertTo-SecureString $Value -AsPlainText -Force)
}
$null = New-Item -ItemType Directory -Force $local
@{
    User = 'novamart_app'
    DatabasePassword = Protect-Local $appPassword
    Jwt = Protect-Local (New-RandomSecret)
    Admin = Protect-Local $admin
    Customer = Protect-Local $customer
} | ConvertTo-Json | Set-Content -Encoding UTF8 (Join-Path $local 'mysql.dpapi.json')
@{
    SchemaExisted = [bool]$schema
    TablesBefore = @($tables -split '\r?\n' | Where-Object { $_ })
    MySql = $markers
    AccountCreated = !$account
} | ConvertTo-Json | Set-Content -Encoding UTF8 (Join-Path $local 'mysql-status.json')
Write-Host 'Xong. Da luu cau hinh cuc bo ma hoa Windows DPAPI. Co the dong cua so.'

param(
    [string]$ProjectRoot = (Get-Location).Path,
    [switch]$Verify,
    [string]$TestDbUrl,
    [string]$TestDbUser
)
$ErrorActionPreference = 'Stop'
$config = Get-Content -Raw (Join-Path $ProjectRoot '.local/mysql.dpapi.json') | ConvertFrom-Json
$previousGeminiKey = $env:GEMINI_API_KEY
$previousGeminiModel = $env:GEMINI_MODEL
$previousSePaySecret = $env:SEPAY_WEBHOOK_SECRET

if ($TestDbUrl -and (!$Verify -or !$TestDbUser -or
        $TestDbUrl -notmatch '^jdbc:mysql://(?:127\.0\.0\.1|localhost):[0-9]{1,5}/(novamart_test(?:_[a-zA-Z0-9_]+)?)$')) {
    throw 'A MySQL test run requires -Verify, -TestDbUser and a local novamart_test schema.'
}
$testSchema = if ($TestDbUrl) { ([Uri]($TestDbUrl.Substring(5))).AbsolutePath.TrimStart('/') }

function Unprotect-Local([string]$Value) {
    $secret = ConvertTo-SecureString $Value
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
    try { [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer) }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
        $secret.Dispose()
    }
}

Push-Location $ProjectRoot
try {
    $env:NOVAMART_DB_URL = 'jdbc:mysql://127.0.0.1:3306/novamart_db'
    $env:NOVAMART_DB_USER = $config.User
    $env:NOVAMART_DB_PASSWORD = Unprotect-Local $config.DatabasePassword
    $env:NOVAMART_JWT_SECRET = Unprotect-Local $config.Jwt
    $env:NOVAMART_DEMO_ADMIN_PASSWORD = Unprotect-Local $config.Admin
    $env:NOVAMART_DEMO_CUSTOMER_PASSWORD = Unprotect-Local $config.Customer
    $env:SPRING_PROFILES_ACTIVE = 'dev'
    if ($Verify) {
        $env:NOVAMART_TEST_MYSQL = 'false'
        if ($TestDbUrl) {
            $env:NOVAMART_DB_URL = $TestDbUrl
            $env:NOVAMART_DB_USER = $TestDbUser
            $env:NOVAMART_DB_PASSWORD = $env:NOVAMART_TEST_DB_PASSWORD
            $env:NOVAMART_TEST_SCHEMA = $testSchema
            $env:NOVAMART_TEST_MYSQL = 'true'
        }
        .\mvnw.cmd -B -ntp verify
    } else {
        if ($env:SEPAY_TEST_ENABLED -eq 'true' -and !$env:SEPAY_WEBHOOK_SECRET) {
            $sePayConfig = Get-Content -Raw -LiteralPath (Join-Path $ProjectRoot '.local/sepay.dpapi.json') | ConvertFrom-Json
            $env:SEPAY_WEBHOOK_SECRET = Unprotect-Local $sePayConfig.WebhookSecret
        }
        $geminiPath = Join-Path $ProjectRoot '.local/gemini.dpapi.json'
        if (Test-Path -LiteralPath $geminiPath -PathType Leaf) {
            $gemini = Get-Content -Raw -LiteralPath $geminiPath | ConvertFrom-Json
            if (!$env:GEMINI_API_KEY) { $env:GEMINI_API_KEY = Unprotect-Local $gemini.ApiKey }
            if (!$env:GEMINI_MODEL -and $gemini.Model) { $env:GEMINI_MODEL = $gemini.Model }
        }
        $java = Join-Path $env:JAVA_HOME 'bin/java.exe'
        $runtimeJar = Join-Path $ProjectRoot ('.local/runtime-' + [Guid]::NewGuid().ToString('N') + '.jar')
        Copy-Item -LiteralPath 'target/novamart-backend-0.1.0-SNAPSHOT.jar' -Destination $runtimeJar
        try {
            & $java -jar $runtimeJar --debug=false
            $javaExit = $LASTEXITCODE
        } finally {
            Remove-Item -LiteralPath $runtimeJar -ErrorAction SilentlyContinue
        }
        $global:LASTEXITCODE = $javaExit
    }
    if ($LASTEXITCODE) { throw "Maven exited with code $LASTEXITCODE" }
} finally {
    $env:GEMINI_API_KEY = $previousGeminiKey
    $env:GEMINI_MODEL = $previousGeminiModel
    $env:SEPAY_WEBHOOK_SECRET = $previousSePaySecret
    Remove-Item Env:NOVAMART_DB_PASSWORD, Env:NOVAMART_JWT_SECRET, Env:NOVAMART_DEMO_ADMIN_PASSWORD, Env:NOVAMART_DEMO_CUSTOMER_PASSWORD, Env:NOVAMART_TEST_MYSQL, Env:NOVAMART_TEST_SCHEMA -ErrorAction SilentlyContinue
    Pop-Location
}

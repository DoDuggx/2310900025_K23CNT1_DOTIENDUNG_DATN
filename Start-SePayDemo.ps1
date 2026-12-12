[CmdletBinding()]
param([switch]$CheckOnly, [switch]$Rehearsal, [switch]$NoBrowser)

$ErrorActionPreference = 'Stop'
$backend = Join-Path $PSScriptRoot 'Backend/NovaMart_Backend'
$local = Join-Path $backend '.local'
$settings = Get-Content -Raw -LiteralPath (Join-Path $local 'sepay-demo.json') | ConvertFrom-Json
if (![IO.Path]::IsPathRooted($settings.CliPath) -or (Split-Path $settings.CliPath -Leaf) -ne 'sepay.exe' -or
    !(Test-Path -LiteralPath $settings.CliPath -PathType Leaf) -or
    $settings.Webhook -notmatch '^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$') {
    throw 'Install the SePay CLI and configure the existing Sandbox webhook in .local/sepay-demo.json.'
}
if (!(Test-Path -LiteralPath (Join-Path $local 'sepay.dpapi.json') -PathType Leaf)) {
    throw 'Save the existing SePay Test Mode Webhook Secret with Set-NovaMartSePay.ps1.'
}

$cli = (Resolve-Path -LiteralPath $settings.CliPath).ProviderPath
$sandboxStatus = & $cli auth status --env sandbox --output json --no-input
if ($LASTEXITCODE -ne 0) { throw 'Sign in to the existing SePay Sandbox CLI profile before starting NovaMart.' }
$webhooks = (& $cli webhook list --env sandbox --output json --no-input | Out-String) | ConvertFrom-Json
if ($LASTEXITCODE -ne 0) { throw 'Could not verify the existing Sandbox webhook.' }
$matchingWebhook = @($webhooks | Where-Object {
    $_.id -ceq $settings.Webhook -and $_.active -and $_.authen_type -eq 'HMAC_SHA256' -and
    $_.delivery_mode -eq 'listen' -and $_.event_type -eq 'In_only'
})
if ($matchingWebhook.Count -ne 1) { throw 'The configured Sandbox webhook is no longer an active HMAC CLI receiver.' }

if ($CheckOnly) {
    Write-Host 'SePay Sandbox CLI authentication, existing HMAC webhook and local DPAPI configuration checked.'
    return
}
if ($Rehearsal) {
    $port = 8090
    $front = 5182
    $mysql = 56519
} else {
    $port = 8080
    $front = 5173
    $mysql = 3306
}
$forward = "http://127.0.0.1:$port/api/v1/payments/sepay/webhook"
$lock = [Threading.Mutex]::new($false, 'Local\NovaMart.SePayDemo')
$locked = $false
$vars = 'SEPAY_TEST_ENABLED','SPRING_DATASOURCE_URL','SPRING_DATASOURCE_USERNAME','SPRING_DATASOURCE_PASSWORD'
$previous = @{}
foreach ($var in $vars) { $previous[$var] = [Environment]::GetEnvironmentVariable($var,'Process') }
try {
    try { $locked = $lock.WaitOne([TimeSpan]::FromSeconds(60)) }
    catch [Threading.AbandonedMutexException] { $locked = $true }
    if (!$locked) { throw 'Another NovaMart SePay startup is in progress.' }

    if ($Rehearsal) {
        $cfg = Get-Content -Raw -LiteralPath (Join-Path $local 'rehearsal-mysql.dpapi.json') | ConvertFrom-Json
        $l = @(Get-NetTCPConnection -LocalPort 56519 -State Listen)
        if ($cfg.Port -ne 56519 -or $l.Count -ne 1 -or $l[0].LocalAddress -ne '127.0.0.1') { throw 'MySQL QA is unavailable.' }
        $owner = Get-CimInstance Win32_Process -Filter "ProcessId=$($l[0].OwningProcess)"
        if ($owner.Name -ne 'mysqld.exe' -or $owner.CommandLine -notmatch 'NovaMart-Week8-20261210[/\\]qa[/\\]data') {
            throw 'Unexpected MySQL QA process.'
        }
        $qaPassword = ConvertTo-SecureString $cfg.Password
        try {
            $env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:56519/novamart_release_rehearsal'
            $env:SPRING_DATASOURCE_USERNAME = 'root'
            $env:SPRING_DATASOURCE_PASSWORD = [Net.NetworkCredential]::new('', $qaPassword).Password
        } finally { $qaPassword.Dispose() }
    } else {
        $listeners = @(Get-CimInstance Win32_Process -Filter "Name='sepay.exe'" | Where-Object {
            $_.CommandLine -match '\bwebhook\s+listen\b' -and
            ($_.CommandLine -match [regex]::Escape($settings.Webhook) -or $_.CommandLine -notmatch '--webhook\s')
        })
        if ($listeners.Count -gt 1 -or ($listeners.Count -eq 1 -and
            ($listeners[0].CommandLine -notmatch [regex]::Escape($forward) -or
             $listeners[0].CommandLine -notmatch [regex]::Escape($settings.Webhook) -or
             $listeners[0].CommandLine -notmatch '--env\s+sandbox\b'))) {
            throw 'A SePay listener already handles this webhook. Stop the previous QA listener during the approved cutover.'
        }
        $env:SPRING_DATASOURCE_URL = $null
        $env:SPRING_DATASOURCE_USERNAME = $null
        $env:SPRING_DATASOURCE_PASSWORD = $null
    }
    $env:SEPAY_TEST_ENABLED = 'true'
    & (Join-Path $PSScriptRoot 'Start-All.ps1') -BackendPort $port -FrontendPort $front -MySqlPort $mysql -NoBrowser:$NoBrowser
    $options = Invoke-RestMethod "http://127.0.0.1:$port/api/v1/payments/sepay/options" -TimeoutSec 5
    if (!$options.enabled) { throw 'The started Backend did not enable SePay Test Mode.' }
    if ($Rehearsal) {
        Write-Host 'Rehearsal uses the restored QA schema. The existing Sandbox listener remains on the QA system.'
    } elseif ($listeners.Count -eq 1) {
        Write-Host 'Reusing the running SePay Sandbox listener.'
    } else {
        $log = Join-Path $local ('sepay-listen/' + (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
        New-Item -ItemType Directory -Path $log -Force | Out-Null
        $stdout = Join-Path $log 'listen.log'
        $stderr = Join-Path $log 'listen-error.log'
        $proc = Start-Process -FilePath $cli -WindowStyle Hidden -PassThru -WorkingDirectory $PSScriptRoot `
            -ArgumentList @('webhook','listen','--env','sandbox','--webhook',$settings.Webhook,
                '--forward',$forward,'--events','payment_in','--no-input','--no-color') `
            -RedirectStandardOutput $stdout -RedirectStandardError $stderr
        $wait = [Diagnostics.Stopwatch]::StartNew()
        do {
            if ($proc.HasExited) { throw "SePay Sandbox listener exited. See $log." }
            $ready = Select-String -LiteralPath @($stdout,$stderr) -SimpleMatch "Listening for sandbox events" -Quiet -ErrorAction SilentlyContinue
            if ($ready) { break }
            Start-Sleep -Milliseconds 250
        } while ($wait.Elapsed.TotalSeconds -lt 20)
        if (!$ready) { throw "Could not confirm SePay Sandbox listener readiness. See $log." }
        Write-Host "SePay Sandbox listener ready on Backend $port."
    }
} finally {
    foreach ($var in $vars) { [Environment]::SetEnvironmentVariable($var,$previous[$var],'Process') }
    if ($locked) { $lock.ReleaseMutex() }
    $lock.Dispose()
}

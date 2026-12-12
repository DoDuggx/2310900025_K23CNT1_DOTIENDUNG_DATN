[CmdletBinding()]
param(
    [ValidateRange(1, 65535)]
    [int]$BackendPort = 8080,
    [ValidateRange(1, 65535)]
    [int]$FrontendPort = 5173,
    [ValidateRange(1, 65535)]
    [int]$MySqlPort = 3306,
    [ValidateRange(5, 180)]
    [int]$TimeoutSeconds = 45,
    [switch]$NoBrowser
)

$ErrorActionPreference = 'Stop'
$backend = Join-Path $PSScriptRoot 'Backend/NovaMart_Backend'
$frontend = Join-Path $PSScriptRoot 'Frontend/NovaMart_Frontend'
$frontOrigin = "http://localhost:$FrontendPort"
$apiBase = "http://localhost:$BackendPort/api/v1"
$site = "$frontOrigin/san-pham"
$backendProbe = "http://127.0.0.1:$BackendPort/api/v1"
$frontendProbe = "http://127.0.0.1:$FrontendPort"
$runtimePrefix = Join-Path $backend '.local/runtime-'
$viteScript = Join-Path $frontend 'node_modules/vite/bin/vite.js'

function Test-ListeningPort([int]$Port) {
    $listeners = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
    return $Port -in $listeners.Port
}

function Test-WorkspaceListener([int]$Port, [string]$Executable, [string]$ExpectedPath) {
    $listeners = Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue
    foreach ($listener in $listeners) {
        $owner = Get-CimInstance Win32_Process -Filter "ProcessId=$($listener.OwningProcess)"
        if ($owner.Name -eq $Executable -and $owner.CommandLine -and
            $owner.CommandLine.IndexOf($ExpectedPath, [StringComparison]::OrdinalIgnoreCase) -ge 0) {
            return $true
        }
    }
    return $false
}

function Test-NovaBackend {
    try {
        $products = Invoke-RestMethod "$backendProbe/products?size=1" -TimeoutSec 3
        $categories = Invoke-WebRequest "$backendProbe/categories" -UseBasicParsing -TimeoutSec 3
        return $null -ne $products.totalElements -and
            $null -ne $products.content -and $categories.Content.TrimStart().StartsWith('[')
    } catch {
        return $false
    }
}

function Test-NovaFrontend {
    try {
        $page = Invoke-WebRequest "$frontendProbe/san-pham" -UseBasicParsing -TimeoutSec 3
        $module = Invoke-WebRequest "$frontendProbe/src/services/apiClient.js" -UseBasicParsing -TimeoutSec 3
        $apiJson = ConvertTo-Json -InputObject $apiBase -Compress
        return $page.Content -match '(?i)<title>[^<]*NovaMart' -and
            $module.Content -match ('"VITE_API_BASE_URL"\s*:\s*' + [regex]::Escape($apiJson)) -and
            $module.Content -match '"VITE_DEMO_MODE"\s*:\s*"false"'
    } catch {
        return $false
    }
}

function Wait-NovaComponent([string]$Name, [scriptblock]$Check, [Diagnostics.Process]$Process, [string]$LogDirectory) {
    $timer = [Diagnostics.Stopwatch]::StartNew()
    do {
        if (& $Check) { return }
        if ($Process.HasExited) { throw "$Name stopped before it became ready. See $LogDirectory." }
        Start-Sleep -Milliseconds 500
    } while ($timer.Elapsed.TotalSeconds -lt $TimeoutSeconds)
    throw "$Name did not become ready within $TimeoutSeconds seconds. See $LogDirectory."
}

if (@($MySqlPort, $BackendPort, $FrontendPort | Sort-Object -Unique).Count -ne 3) {
    throw 'MySQL, Backend and Frontend need three different ports.'
}

$mutex = [Threading.Mutex]::new($false, 'Local\NovaMart.StartAll')
$locked = $false
$childSettings = @{}
foreach ($name in @('NOVAMART_SERVER_PORT', 'NOVAMART_SERVER_ADDRESS', 'NOVAMART_FRONTEND_ORIGIN', 'VITE_API_BASE_URL', 'VITE_DEMO_MODE')) {
    $childSettings[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
}
try {
    try { $locked = $mutex.WaitOne([TimeSpan]::FromSeconds($TimeoutSeconds)) }
    catch [Threading.AbandonedMutexException] { $locked = $true }
    if (!$locked) { throw 'Another Start-All run is still in progress.' }

    $mysql = Get-Service -Name MySQL80 -ErrorAction SilentlyContinue
    if ($MySqlPort -eq 3306) {
        if (!$mysql) { throw 'The MySQL80 service is missing.' }
        if ($mysql.Status -eq 'Stopped') {
            try { Start-Service -Name MySQL80 }
            catch { throw 'Could not start MySQL80. Run Start-Service MySQL80 in administrator PowerShell and retry.' }
        }
        $mysql.WaitForStatus([System.ServiceProcess.ServiceControllerStatus]::Running, [TimeSpan]::FromSeconds($TimeoutSeconds))
        $dbTimer = [Diagnostics.Stopwatch]::StartNew()
        while (!(Test-ListeningPort $MySqlPort) -and $dbTimer.Elapsed.TotalSeconds -lt $TimeoutSeconds) {
            Start-Sleep -Milliseconds 500
        }
    }
    if (!(Test-ListeningPort $MySqlPort)) {
        throw "MySQL is not listening on port $MySqlPort."
    }
    if ($MySqlPort -ne 3306 -and $env:SPRING_DATASOURCE_URL -notmatch "^jdbc:mysql://127\.0\.0\.1:${MySqlPort}/novamart_[a-zA-Z0-9_]+$") {
        throw 'A custom MySQL port requires SPRING_DATASOURCE_URL for a local NovaMart database.'
    }

    $backendRunning = Test-ListeningPort $BackendPort
    $frontendRunning = Test-ListeningPort $FrontendPort
    if ($backendRunning -and !(Test-WorkspaceListener $BackendPort 'java.exe' $runtimePrefix)) {
        throw "Port $BackendPort belongs to another process or workspace. Close the matching NovaMart launcher or choose another port."
    }
    if ($frontendRunning -and !(Test-WorkspaceListener $FrontendPort 'node.exe' $viteScript)) {
        throw "Port $FrontendPort belongs to another process or workspace. Close the matching NovaMart launcher or choose another port."
    }
    if ($backendRunning -and !(Test-NovaBackend)) {
        throw "Port $BackendPort is occupied and did not return the NovaMart catalog."
    }
    if ($frontendRunning -and !(Test-NovaFrontend)) {
        throw "Port $FrontendPort is occupied and did not serve NovaMart in API mode for $apiBase."
    }

    if (!$backendRunning) {
        if (!$env:JAVA_HOME -or !(Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin/java.exe') -PathType Leaf)) {
            throw 'Set JAVA_HOME to a JDK 21 installation.'
        }
        $java = Join-Path $env:JAVA_HOME 'bin/java.exe'
        $javaInfo = (& $java --version | Out-String) -split '\r?\n' | Select-Object -First 1
        if ($LASTEXITCODE -ne 0 -or $javaInfo -notmatch '^(?:openjdk|java) 21(?:[.\s]|$)') {
            throw 'JAVA_HOME must point to JDK 21.'
        }
        foreach ($needed in @('scripts/Start-NovaMart.ps1', 'target/novamart-backend-0.1.0-SNAPSHOT.jar', '.local/mysql.dpapi.json')) {
            if (!(Test-Path -LiteralPath (Join-Path $backend $needed) -PathType Leaf)) {
                throw "Backend is missing $needed. See the setup steps in README.md."
            }
        }
        if (!$env:GEMINI_API_KEY -and !(Test-Path -LiteralPath (Join-Path $backend '.local/gemini.dpapi.json') -PathType Leaf)) {
            Write-Warning 'Gemini is not configured. Catalog can start. Use Set-NovaMartGemini.ps1 to enable Nova Assistant.'
        }
    }

    if (!$frontendRunning) {
        $node = Get-Command node.exe -ErrorAction SilentlyContinue
        if (!$node -or !(Test-Path -LiteralPath $viteScript -PathType Leaf)) {
            throw 'Frontend needs Node.js and dependencies. Run npm.cmd ci in Frontend/NovaMart_Frontend.'
        }
    }

    if (!$backendRunning -or !$frontendRunning) {
        $logDirectory = Join-Path $backend ('.local/start-all/' + (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
        New-Item -ItemType Directory -Path $logDirectory -Force | Out-Null
    }
    if (!$backendRunning) {
        $env:NOVAMART_SERVER_PORT = [string]$BackendPort
        $env:NOVAMART_SERVER_ADDRESS = '127.0.0.1'
        $env:NOVAMART_FRONTEND_ORIGIN = $frontOrigin
        $process = Start-Process powershell.exe -WorkingDirectory $backend -WindowStyle Hidden -PassThru `
            -ArgumentList @('-NoProfile','-ExecutionPolicy','Bypass','-File','.\scripts\Start-NovaMart.ps1') `
            -RedirectStandardOutput (Join-Path $logDirectory 'backend.log') `
            -RedirectStandardError (Join-Path $logDirectory 'backend-error.log')
        Wait-NovaComponent 'Backend' ${function:Test-NovaBackend} $process $logDirectory
        if (!(Test-WorkspaceListener $BackendPort 'java.exe' $runtimePrefix)) { throw "Unexpected Backend owner on $BackendPort." }
        Write-Host "Backend ready at $apiBase"
    } else {
        Write-Host "Reusing NovaMart Backend at $apiBase"
    }

    if (!$frontendRunning) {
        $env:VITE_API_BASE_URL = $apiBase
        $env:VITE_DEMO_MODE = 'false'
        $process = Start-Process $node.Source -WorkingDirectory $frontend -WindowStyle Hidden -PassThru `
            -ArgumentList @(('"' + $viteScript + '"'),'--host','127.0.0.1','--port',"$FrontendPort",'--strictPort') `
            -RedirectStandardOutput (Join-Path $logDirectory 'frontend.log') `
            -RedirectStandardError (Join-Path $logDirectory 'frontend-error.log')
        Wait-NovaComponent 'Frontend' ${function:Test-NovaFrontend} $process $logDirectory
        if (!(Test-WorkspaceListener $FrontendPort 'node.exe' $viteScript)) { throw "Unexpected Frontend owner on $FrontendPort." }
    } else {
        Write-Host "Reusing NovaMart Frontend at $frontOrigin"
    }

    Write-Host "NovaMart is ready: $site"
    if (!$NoBrowser) { Start-Process $site }
} finally {
    foreach ($name in $childSettings.Keys) {
        [Environment]::SetEnvironmentVariable($name, $childSettings[$name], 'Process')
    }
    if ($locked) { $mutex.ReleaseMutex() }
    $mutex.Dispose()
}

# =============================================================================
# MAFIOSO End-to-End Smoke Test Suite (Windows PowerShell)
# Usage: .\scripts\ops\smoke-test.ps1 -BaseUrl http://localhost
# =============================================================================
param(
    [string]$BaseUrl = "http://localhost",
    [switch]$RequireProdHeaders
)

$ErrorActionPreference = "Stop"
$BaseUrl = $BaseUrl.TrimEnd("/")
$script:Passed = 0
$script:Failed = 0

function Pass([string]$Msg) {
    $script:Passed++
    Write-Host "[PASS] $Msg" -ForegroundColor Green
}

function Fail([string]$Msg) {
    $script:Failed++
    Write-Host "[FAIL] $Msg" -ForegroundColor Red
}

function Invoke-Probe([string]$Method, [string]$Path, [hashtable]$Headers = @{}, [string]$Body = "", $Session = $null) {
    $uri = "$BaseUrl$Path"
    $params = @{
        Uri = $uri
        Method = $Method
        TimeoutSec = 15
        UseBasicParsing = $true
    }
    if ($Headers.Count -gt 0) { $params["Headers"] = $Headers }
    if ($Body.Length -gt 0) {
        $params["Body"] = $Body
        $params["ContentType"] = "application/json"
    }
    if ($null -ne $Session) { $params["WebSession"] = $Session }

    try {
        $resp = Invoke-WebRequest @params
        return [pscustomobject]@{
            StatusCode = [int]$resp.StatusCode
            Headers = $resp.Headers
            Content = $resp.Content
        }
    } catch {
        $webResp = $_.Exception.Response
        if ($null -ne $webResp) {
            $reader = New-Object System.IO.StreamReader($webResp.GetResponseStream())
            $content = $reader.ReadToEnd()
            return [pscustomobject]@{
                StatusCode = [int]$webResp.StatusCode
                Headers = $webResp.Headers
                Content = $content
            }
        }
        throw
    }
}

Write-Host "=== MAFIOSO Smoke Test Suite ($BaseUrl) ==="

foreach ($route in @("/", "/universities", "/scholarships", "/nonexistent-spa-route")) {
    $r = Invoke-Probe "GET" $route
    if ($r.StatusCode -eq 200) { Pass "GET $route returns 200" } else { Fail "GET $route expected 200, got $($r.StatusCode)" }
}

$health = Invoke-Probe "GET" "/api/v1/health"
if ($health.StatusCode -eq 200 -and $health.Content -match '"status"\s*:\s*"UP"') {
    Pass "/api/v1/health returns UP"
} else {
    Fail "/api/v1/health unexpected response: $($health.StatusCode) $($health.Content)"
}

$dbHealth = Invoke-Probe "GET" "/api/v1/health/database"
if ($dbHealth.StatusCode -eq 200 -and $dbHealth.Content -match '"status"\s*:\s*"UP"') {
    Pass "/api/v1/health/database returns UP"
} else {
    Fail "/api/v1/health/database unexpected response: $($dbHealth.StatusCode) $($dbHealth.Content)"
}

foreach ($protectedRoute in @("/api/v1/student/dashboard", "/api/v1/admin/dashboard", "/api/v1/consultant/dashboard")) {
    $r = Invoke-Probe "GET" $protectedRoute
    if ($r.StatusCode -eq 401) { Pass "Unauthenticated GET $protectedRoute returns 401" }
    else { Fail "GET $protectedRoute expected 401, got $($r.StatusCode)" }
}

$loginBody = '{"email":"nobody@example.com","password":"wrong"}'
$noCsrf = Invoke-Probe "POST" "/api/v1/auth/login" @{} $loginBody
if ($noCsrf.StatusCode -eq 403) { Pass "POST /api/v1/auth/login without CSRF returns 403" }
else { Fail "POST /api/v1/auth/login without CSRF expected 403, got $($noCsrf.StatusCode)" }

$ws = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$null = Invoke-Probe "GET" "/api/v1/auth/csrf" @{} "" $ws
$badCsrf = Invoke-Probe "POST" "/api/v1/auth/login" @{ "X-CSRF-Token" = "invalid-token" } $loginBody $ws
if ($badCsrf.StatusCode -eq 403) { Pass "POST /api/v1/auth/login with invalid CSRF returns 403" }
else { Fail "POST /api/v1/auth/login with invalid CSRF expected 403, got $($badCsrf.StatusCode)" }

$rootHeaders = (Invoke-Probe "GET" "/").Headers
foreach ($hdr in @("X-Frame-Options", "X-Content-Type-Options", "Referrer-Policy")) {
    if ($rootHeaders[$hdr]) { Pass "Security header present: $hdr" }
    else { Fail "Missing security header: $hdr" }
}

if ($BaseUrl.StartsWith("https://") -or $RequireProdHeaders) {
    foreach ($hdr in @("Strict-Transport-Security", "Content-Security-Policy")) {
        if ($rootHeaders[$hdr]) { Pass "HTTPS production header present: $hdr" }
        else { Fail "Missing HTTPS production header: $hdr" }
    }
}

$serverHdr = [string]$rootHeaders["Server"]
if ($serverHdr -match "(Apache|Tomcat|Coyote|nginx/\d)") {
    Fail "Server header leaks software version: $serverHdr"
} else {
    Pass "Server header does not expose Tomcat or Nginx version"
}

foreach ($pub in @("/api/v1/public/universities", "/api/v1/public/scholarships")) {
    $r = Invoke-Probe "GET" $pub
    if ($r.StatusCode -eq 200 -and $r.Content -match '"success"\s*:\s*true') {
        Pass "GET $pub returns valid JSON"
    } else {
        Fail "GET $pub failed: $($r.StatusCode)"
    }
}

Write-Host "=== Summary: $script:Passed passed, $script:Failed failed ==="
if ($script:Failed -gt 0) { exit 1 }

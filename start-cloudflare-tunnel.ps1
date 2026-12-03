param(
    [string]$LocalUrl = "http://127.0.0.1:5173",
    [string]$TunnelName = ""
)

$ErrorActionPreference = "Stop"

Write-Host "Checking cloudflared installation..." -ForegroundColor Cyan
$cf = Get-Command cloudflared -ErrorAction SilentlyContinue
if (-not $cf) {
    throw "cloudflared is not installed or not in PATH. Install via: winget install Cloudflare.cloudflared"
}

Write-Host "Checking local HMS backend (port 8080)..." -ForegroundColor Cyan
try {
    $health = Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/health" -TimeoutSec 4
    Write-Host "Backend OK: $($health | ConvertTo-Json -Compress)" -ForegroundColor Green
} catch {
    Write-Warning "Backend is not responding on http://127.0.0.1:8080/api/health. Start Spring Boot before opening the tunnel URL."
}

Write-Host "Checking local Vite frontend (port 5173)..." -ForegroundColor Cyan
try {
    $resp = Invoke-WebRequest -Uri $LocalUrl -UseBasicParsing -TimeoutSec 4
    Write-Host "Frontend OK (HTTP $($resp.StatusCode))" -ForegroundColor Green
} catch {
    Write-Warning "Frontend is not responding on $LocalUrl. Start Vite (`cd hospital-management-frontend; npm run dev`) first."
}

if ($TunnelName -ne "") {
    Write-Host "Starting named Cloudflare Tunnel '$TunnelName'..." -ForegroundColor Cyan
    & cloudflared tunnel run $TunnelName
} else {
    Write-Host "Starting Cloudflare Quick Tunnel -> $LocalUrl (proxies /api -> localhost:8080)..." -ForegroundColor Cyan
    Write-Host "Copy the generated https://*.trycloudflare.com URL below and press Ctrl+C to stop." -ForegroundColor Yellow
    & cloudflared tunnel --url $LocalUrl
}

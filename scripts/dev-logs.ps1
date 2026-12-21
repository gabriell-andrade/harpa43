# Logs do ambiente local: .\dev-logs (backend) ou .\dev-logs db. ASCII only.
param([string]$Alvo = 'back')
$Root = Split-Path -Parent $PSScriptRoot
Set-Location $Root
if ($Alvo -eq 'db') {
    docker compose logs -f --tail 100 db
} else {
    $log = Join-Path $Root '.dev\backend.log'
    if (-not (Test-Path $log)) { Write-Host 'Sem log do backend: rode .\dev primeiro.'; exit 1 }
    Get-Content $log -Tail 50 -Wait
}

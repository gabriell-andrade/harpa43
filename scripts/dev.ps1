# Sobe o ambiente local: banco (Docker) + backend. ASCII only.
param([switch]$NoBrowser)
$ErrorActionPreference = 'Continue'
$Root = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot 'common.ps1')
$DevDir = Join-Path $Root '.dev'
New-Item -ItemType Directory -Force -Path $DevDir | Out-Null
Import-DotEnv $Root
$DbPort = if ($env:DB_PORT) { [int]$env:DB_PORT } else { 5443 }
$BackPort = if ($env:BACKEND_PORT) { [int]$env:BACKEND_PORT } else { 8043 }
Set-Location $Root

docker info *> $null
if ($LASTEXITCODE -ne 0) { Write-Host 'Docker nao esta rodando. Inicie o Docker Desktop e tente de novo.' -ForegroundColor Red; exit 1 }

# Backend: checa a porta antes de subir o banco
$pidFile = Join-Path $DevDir 'pids'
$skip = $false
if (Test-Port $BackPort) {
    $o = Get-PortOwner $BackPort
    if ($o -and $o.Name -match '^java' -and (Test-OwnedByProject $o $Root)) {
        Write-Host "Backend ja esta rodando (porta $BackPort)."
        $skip = $true
    } else {
        Write-Host "A porta $BackPort (backend) esta ocupada por: $(Get-PortDescription $BackPort)." -ForegroundColor Red
        Write-Host 'Libere a porta ou mude BACKEND_PORT no .env. Nada foi encerrado.' -ForegroundColor Yellow
        exit 1
    }
}
# Banco
$dbId = docker compose ps -q db 2>$null
$dbUp = $false
if ($dbId) { $st = docker inspect -f '{{.State.Running}}' @($dbId)[0] 2>$null; $dbUp = ($st -eq 'true') }
if ($dbUp) {
    Write-Host "Banco ja esta rodando (porta $DbPort)."
} else {
    if (Test-Port $DbPort) {
        Write-Host "A porta $DbPort (banco) esta ocupada por: $(Get-PortDescription $DbPort)." -ForegroundColor Red
        Write-Host 'Libere a porta ou mude DB_PORT no .env. Nada foi encerrado.' -ForegroundColor Yellow
        exit 1
    }
    Write-Host 'Subindo o banco...'
    docker compose up -d --wait --wait-timeout 60 db
    if ($LASTEXITCODE -ne 0) { Write-Host 'Banco nao ficou saudavel:' -ForegroundColor Red; docker compose logs --tail 30 db; exit 1 }
}

if (-not $skip) {
    $log = Join-Path $DevDir 'backend.log'
    Write-Host 'Subindo o backend...'
    $proc = Start-Process cmd.exe -ArgumentList "/c .\mvnw.cmd spring-boot:run > ""$log"" 2>&1" -WorkingDirectory (Join-Path $Root 'backend') -WindowStyle Hidden -PassThru
    Set-Content -Path $pidFile -Value "backend=$($proc.Id)"
    if (-not (Wait-Port $BackPort 180)) {
        Write-Host 'Backend nao respondeu a tempo. Ultimas linhas do log:' -ForegroundColor Red
        if (Test-Path $log) { Get-Content $log -Tail 20 }
        exit 1
    }
}
$ok = $false
$end = (Get-Date).AddSeconds(60)
while ((Get-Date) -lt $end) {
    try { $r = Invoke-WebRequest -Uri "http://localhost:$BackPort/" -UseBasicParsing -TimeoutSec 5; if ($r.StatusCode -eq 200) { $ok = $true; break } } catch { }
    Start-Sleep -Seconds 1
}
if (-not $ok) {
    Write-Host "GET / nao retornou 200. Ultimas linhas do log:" -ForegroundColor Red
    $log = Join-Path $DevDir 'backend.log'
    if (Test-Path $log) { Get-Content $log -Tail 20 }
    exit 1
}
Write-Host ''
Write-Host "App:   http://localhost:$BackPort" -ForegroundColor Green
Write-Host "Banco: localhost:$DbPort"
Write-Host 'Logs: .\dev-logs   Parar: .\dev-stop'
if (-not $NoBrowser) { Start-Process "http://localhost:$BackPort" }

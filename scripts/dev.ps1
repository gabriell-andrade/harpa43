# Sobe o ambiente local: banco (Docker) + backend + front (Vite). ASCII only.
param([switch]$NoBrowser)
$ErrorActionPreference = 'Continue'
$Root = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot 'common.ps1')
$DevDir = Join-Path $Root '.dev'
New-Item -ItemType Directory -Force -Path $DevDir | Out-Null
Import-DotEnv $Root
$DbPort = if ($env:DB_PORT) { [int]$env:DB_PORT } else { 5443 }
$BackPort = if ($env:BACKEND_PORT) { [int]$env:BACKEND_PORT } else { 8043 }
$FrontPort = if ($env:FRONTEND_PORT) { [int]$env:FRONTEND_PORT } else { 5143 }
Set-Location $Root

docker info *> $null
if ($LASTEXITCODE -ne 0) { Write-Host 'Docker nao esta rodando. Inicie o Docker Desktop e tente de novo.' -ForegroundColor Red; exit 1 }

$pidFile = Join-Path $DevDir 'pids'

function Set-PidEntry([string]$File, [string]$Key, [int]$Id) {
    # Atualiza so a linha da chave, preservando as demais.
    $lines = @()
    if (Test-Path $File) { $lines = @(Get-Content $File | Where-Object { $_ -match '^\w+=\d+$' -and $_ -notmatch "^$Key=" }) }
    $lines += "$Key=$Id"
    Set-Content -Path $File -Value $lines
}

# Checa as portas do backend e do front antes de subir qualquer coisa
$skipBack = $false
if (Test-Port $BackPort) {
    $o = Get-PortOwner $BackPort
    if ($o -and $o.Name -match '^java' -and (Test-OwnedByProject $o $Root)) {
        Write-Host "Backend ja esta rodando (porta $BackPort)."
        $skipBack = $true
    } else {
        Write-Host "A porta $BackPort (backend) esta ocupada por: $(Get-PortDescription $BackPort)." -ForegroundColor Red
        Write-Host 'Libere a porta ou mude BACKEND_PORT no .env. Nada foi encerrado.' -ForegroundColor Yellow
        exit 1
    }
}
$skipFront = $false
if (Test-Port $FrontPort) {
    $o = Get-PortOwner $FrontPort
    if ($o -and $o.Name -match '^node' -and (Test-OwnedByProject $o $Root)) {
        Write-Host "Front ja esta rodando (porta $FrontPort)."
        $skipFront = $true
    } else {
        Write-Host "A porta $FrontPort (front) esta ocupada por: $(Get-PortDescription $FrontPort)." -ForegroundColor Red
        Write-Host 'Libere a porta ou mude FRONTEND_PORT no .env. Nada foi encerrado.' -ForegroundColor Yellow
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

# Backend
if (-not $skipBack) {
    $log = Join-Path $DevDir 'backend.log'
    Write-Host 'Subindo o backend...'
    $proc = Start-Process cmd.exe -ArgumentList "/c .\mvnw.cmd spring-boot:run > ""$log"" 2>&1" -WorkingDirectory (Join-Path $Root 'backend') -WindowStyle Hidden -PassThru
    Set-PidEntry $pidFile 'backend' $proc.Id
    if (-not (Wait-Port $BackPort 180)) {
        Write-Host 'Backend nao respondeu a tempo. Ultimas linhas do log:' -ForegroundColor Red
        if (Test-Path $log) { Get-Content $log -Tail 20 }
        exit 1
    }
}
$ok = $false
$end = (Get-Date).AddSeconds(60)
while ((Get-Date) -lt $end) {
    try { $r = Invoke-WebRequest -Uri "http://localhost:$BackPort/actuator/health" -UseBasicParsing -TimeoutSec 5; if ($r.StatusCode -eq 200) { $ok = $true; break } } catch { }
    Start-Sleep -Seconds 1
}
if (-not $ok) {
    Write-Host 'GET /actuator/health nao retornou 200. Ultimas linhas do log:' -ForegroundColor Red
    $log = Join-Path $DevDir 'backend.log'
    if (Test-Path $log) { Get-Content $log -Tail 20 }
    exit 1
}

# Dependencias do front
$front = Join-Path $Root 'frontend'
$nm = Join-Path $front 'node_modules'
$nmLock = Join-Path $nm '.package-lock.json'
$lock = Join-Path $front 'package-lock.json'
$needInstall = $false
if (-not (Test-Path $nm)) { $needInstall = $true }
elseif ((Test-Path $lock) -and ((-not (Test-Path $nmLock)) -or ((Get-Item $lock).LastWriteTime -gt (Get-Item $nmLock).LastWriteTime))) { $needInstall = $true }
if ($needInstall -and -not $skipFront) {
    $ilog = Join-Path $DevDir 'npm-install.log'
    Write-Host 'Instalando dependencias do front (npm ci)...'
    Push-Location $front
    npm.cmd ci > $ilog 2>&1
    $code = $LASTEXITCODE
    Pop-Location
    if ($code -ne 0) { Write-Host 'npm ci falhou. Ultimas linhas do log:' -ForegroundColor Red; Get-Content $ilog -Tail 20; exit 1 }
}

# Front
$flog = Join-Path $DevDir 'frontend.log'
if (-not $skipFront) {
    Write-Host 'Subindo o front...'
    $fp = Start-Process cmd.exe -ArgumentList "/c npm.cmd run dev > ""$flog"" 2>&1" -WorkingDirectory $front -WindowStyle Hidden -PassThru
    Set-PidEntry $pidFile 'frontend' $fp.Id
}
$okFront = $false
if (Wait-Port $FrontPort 90) {
    $end = (Get-Date).AddSeconds(30)
    while ((Get-Date) -lt $end) {
        try { $r = Invoke-WebRequest -Uri "http://localhost:$FrontPort/actuator/health" -UseBasicParsing -TimeoutSec 5; if ($r.StatusCode -eq 200) { $okFront = $true; break } } catch { }
        Start-Sleep -Seconds 1
    }
}
if (-not $okFront) {
    Write-Host 'Front nao respondeu a tempo (ou o proxy nao chegou ao backend). Ultimas linhas do log:' -ForegroundColor Red
    if (Test-Path $flog) { Get-Content $flog -Tail 20 }
    exit 1
}

Write-Host ''
Write-Host "App:    http://localhost:$FrontPort" -ForegroundColor Green
Write-Host "API:    http://localhost:$BackPort"
Write-Host "Saude:  http://localhost:$BackPort/actuator/health"
Write-Host "Banco:  localhost:$DbPort"
Write-Host 'Logs: .\dev-logs [front|db]   Parar: .\dev-stop'
if (-not $NoBrowser) { Start-Process "http://localhost:$FrontPort" }

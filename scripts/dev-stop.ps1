# Para o ambiente local. -KeepDb mantem o banco rodando. Nunca apaga volumes. ASCII only.
param([switch]$KeepDb)
$ErrorActionPreference = 'Continue'
$Root = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot 'common.ps1')
Import-DotEnv $Root
$BackPort = if ($env:BACKEND_PORT) { [int]$env:BACKEND_PORT } else { 8043 }
$FrontPort = if ($env:FRONTEND_PORT) { [int]$env:FRONTEND_PORT } else { 5143 }
Set-Location $Root
$pidFile = Join-Path $Root '.dev\pids'

if (Test-Path $pidFile) {
    foreach ($line in Get-Content $pidFile) {
        if ($line -match '^(\w+)=(\d+)$') {
            $name = $Matches[1]; $id = [int]$Matches[2]
            $p = Get-CimInstance Win32_Process -Filter "ProcessId = $id" -ErrorAction SilentlyContinue
            if ($p -and (Test-OwnedByProject ([pscustomobject]@{ Pid = [int]$p.ProcessId; CommandLine = [string]$p.CommandLine }) $Root)) {
                taskkill /PID $id /T /F *> $null
                Write-Host "Encerrado $name (PID $id)."
            } else {
                Write-Host "PID $id ($name) antigo ou nao e deste projeto: ignorado." -ForegroundColor Yellow
            }
        }
    }
    Remove-Item $pidFile -Force -ErrorAction SilentlyContinue
}

if (Test-Port $BackPort) {
    $o = Get-PortOwner $BackPort
    if ($o -and $o.Name -match '^java' -and (Test-OwnedByProject $o $Root)) {
        taskkill /PID $o.Pid /T /F *> $null
        Write-Host "Encerrado java restante na porta $BackPort (PID $($o.Pid))."
    } else {
        Write-Host "Porta $BackPort ocupada por $(Get-PortDescription $BackPort), que nao e deste projeto: mantido." -ForegroundColor Yellow
    }
}

if (Test-Port $FrontPort) {
    $o = Get-PortOwner $FrontPort
    if ($o -and $o.Name -match '^node' -and (Test-OwnedByProject $o $Root)) {
        taskkill /PID $o.Pid /T /F *> $null
        Write-Host "Encerrado node restante na porta $FrontPort (PID $($o.Pid))."
    } else {
        Write-Host "Porta $FrontPort ocupada por $(Get-PortDescription $FrontPort), que nao e deste projeto: mantido." -ForegroundColor Yellow
    }
}

if (-not $KeepDb) {
    docker compose stop db
} else {
    Write-Host 'Banco mantido (-KeepDb).'
}

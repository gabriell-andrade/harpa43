# Funcoes comuns dos scripts de ambiente local (ASCII only).
function Test-Port([int]$Port) {
    foreach ($addr in @('127.0.0.1', '::1')) {
        $fam = if ($addr -eq '::1') { [System.Net.Sockets.AddressFamily]::InterNetworkV6 } else { [System.Net.Sockets.AddressFamily]::InterNetwork }
        $c = New-Object System.Net.Sockets.TcpClient($fam)
        try {
            $iar = $c.BeginConnect($addr, $Port, $null, $null)
            if ($iar.AsyncWaitHandle.WaitOne(300) -and $c.Connected) { return $true }
        } catch { } finally { $c.Close() }
    }
    return $false
}
function Wait-Port([int]$Port, [int]$TimeoutSec) {
    $end = (Get-Date).AddSeconds($TimeoutSec)
    while ((Get-Date) -lt $end) {
        if (Test-Port $Port) { return $true }
        Start-Sleep -Milliseconds 500
    }
    return $false
}
function Import-DotEnv([string]$Root) {
    # Carrega as variaveis do .env da raiz (opcional) no processo atual. Nunca imprime valores.
    $envFile = Join-Path $Root '.env'
    if (-not (Test-Path $envFile)) { return }
    foreach ($line in Get-Content $envFile) {
        if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)\s*$') {
            $v = $Matches[2].Trim()
            if ($v.Length -ge 2 -and (($v.StartsWith('"') -and $v.EndsWith('"')) -or ($v.StartsWith("'") -and $v.EndsWith("'")))) { $v = $v.Substring(1, $v.Length - 2) }
            [Environment]::SetEnvironmentVariable($Matches[1], $v, 'Process')
        }
    }
}
function Get-PortOwner([int]$Port) {
    # Devolve PID, nome e linha de comando de quem escuta a porta (ou $null).
    $conn = Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $conn) { return $null }
    $p = Get-CimInstance Win32_Process -Filter "ProcessId = $($conn.OwningProcess)" -ErrorAction SilentlyContinue
    if (-not $p) { return $null }
    return [pscustomobject]@{ Pid = [int]$p.ProcessId; Name = $p.Name; CommandLine = [string]$p.CommandLine }
}
function Test-OwnedByProject($Proc, [string]$Root) {
    # Verdadeiro so se a linha de comando contem o caminho absoluto da raiz do projeto.
    if (-not $Proc -or -not $Proc.CommandLine) { return $false }
    return $Proc.CommandLine.IndexOf($Root, [System.StringComparison]::OrdinalIgnoreCase) -ge 0
}
function Get-PortDescription([int]$Port) {
    # Descreve quem ocupa a porta; se for o Docker, mostra container e projeto Compose.
    $o = Get-PortOwner $Port
    if (-not $o) { return 'processo desconhecido' }
    if ($o.Name -match 'docker|wslrelay|vpnkit') {
        $lines = docker ps --filter "publish=$Port" --format '{{.Names}}|{{.Label "com.docker.compose.project"}}' 2>$null
        if ($lines) {
            $first = @($lines)[0].Split('|')
            return "container Docker '$($first[0])' (projeto Compose '$($first[1])')"
        }
    }
    return "processo $($o.Name) (PID $($o.Pid))"
}

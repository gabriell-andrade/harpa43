# Importa os hinos do arquivo JSON para o banco (perfil "import" do backend). Sem rede. ASCII only.
param([string]$Arquivo = 'data\hinos-v3.json')
$ErrorActionPreference = 'Continue'
$Root = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot 'common.ps1')
$DevDir = Join-Path $Root '.dev'
New-Item -ItemType Directory -Force -Path $DevDir | Out-Null
Import-DotEnv $Root
$DbPort = if ($env:DB_PORT) { [int]$env:DB_PORT } else { 5443 }
Set-Location $Root

function Fail([string]$Msg) { Write-Host $Msg -ForegroundColor Red; exit 1 }

# 1. Arquivo
$file = if ([System.IO.Path]::IsPathRooted($Arquivo)) { $Arquivo } else { Join-Path $Root $Arquivo }
if (-not (Test-Path -LiteralPath $file -PathType Leaf)) {
    if ($Arquivo -eq 'data\hinos-v3.json') {
        Fail "Arquivo data\hinos-v3.json nao encontrado. Ele faz parte do repositorio: restaure com 'git checkout -- data/hinos-v3.json'."
    }
    Fail "Arquivo nao encontrado: $Arquivo"
}
$file = (Resolve-Path -LiteralPath $file).Path

# 2. Docker e banco
docker info *> $null
if ($LASTEXITCODE -ne 0) { Fail 'Docker nao esta rodando. Inicie o Docker Desktop e tente de novo.' }
$dbId = docker compose ps -q db 2>$null
$dbUp = $false
if ($dbId) { $st = docker inspect -f '{{.State.Running}}' @($dbId)[0] 2>$null; $dbUp = ($st -eq 'true') }
if (-not $dbUp -or -not (Test-Port $DbPort)) {
    Fail 'O banco nao esta no ar. Rode .\dev (ou docker compose up -d --wait db) e tente de novo.'
}

# 3. Java
$java = $null
if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) { $java = Join-Path $env:JAVA_HOME 'bin\java.exe' }
else { $cmd = Get-Command java -ErrorAction SilentlyContinue; if ($cmd) { $java = $cmd.Source } }
if (-not $java) { Fail 'Java nao encontrado. Instale o Java 21 (ou configure JAVA_HOME) e tente de novo.' }

# 4. Build
$blog = Join-Path $DevDir 'importar-hinos-build.log'
Write-Host 'Empacotando o backend...'
Push-Location (Join-Path $Root 'backend')
.\mvnw.cmd -q package -DskipTests > $blog 2>&1
$code = $LASTEXITCODE
Pop-Location
if ($code -ne 0) {
    Write-Host 'O build do backend falhou. Ultimas linhas do log:' -ForegroundColor Red
    Get-Content $blog -Tail 20
    exit 1
}
$jar = Get-ChildItem (Join-Path $Root 'backend\target') -Filter 'harpa-*.jar' -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notlike '*.original' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $jar) { Fail 'Jar do backend nao encontrado em backend\target.' }

# 5. Importacao (primeiro plano)
$report = Join-Path $DevDir 'importacao-hinos.md'
$ilog = Join-Path $DevDir 'importar-hinos.log'
$corr = Join-Path $Root 'data\correcoes.json'
if (Test-Path -LiteralPath $ilog) { Remove-Item -LiteralPath $ilog -Force }
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
Write-Host 'Importando...'
# O relatorio fixo (.dev\importacao-hinos.md) NAO e apagado: so o importador o troca, quando ha mudanca.
& $java '-Dfile.encoding=UTF-8' '-Dstdout.encoding=UTF-8' -jar $jar.FullName `
    '--spring.profiles.active=import' "--harpa.import.file=$file" "--harpa.import.report=$report" "--harpa.import.corrections=$corr" "--harpa.import.report-dir=$DevDir" "--logging.file.name=$ilog" '--logging.threshold.console=OFF'
$jc = $LASTEXITCODE

# 6. Resultado
if ($jc -eq 0) { exit 0 }
Write-Host "A importacao terminou com codigo $jc. Veja .dev\importar-hinos.log e .dev\importacao-hinos.md" -ForegroundColor Red
if (Test-Path $ilog) { Select-String -Path $ilog -Pattern 'ERROR|Caused by' | Select-Object -Last 8 | ForEach-Object { $_.Line } }
exit $jc

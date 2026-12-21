# Revisao das letras: gera achados e lote, e incorpora o lote preenchido. Sem banco, sem Docker, sem rede. ASCII only.
param(
    [int]$Hinos = 50,
    [ValidateSet('', 'alta', 'media', 'baixa', 'todas')][string]$Confianca = '',
    [string]$Categoria = '',
    [switch]$SoIncorporar
)
$ErrorActionPreference = 'Continue'
$Root = Split-Path -Parent $PSScriptRoot
$DevDir = Join-Path $Root '.dev'
New-Item -ItemType Directory -Force -Path $DevDir | Out-Null
Set-Location $Root

function Fail([string]$Msg) { Write-Host $Msg -ForegroundColor Red; exit 1 }

# 1. Java
$java = $null
if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) { $java = Join-Path $env:JAVA_HOME 'bin\java.exe' }
else { $cmd = Get-Command java -ErrorAction SilentlyContinue; if ($cmd) { $java = $cmd.Source } }
if (-not $java) { Fail 'Java nao encontrado. Instale o Java 21 (ou configure JAVA_HOME) e tente de novo.' }

# 2. Arquivos de entrada
foreach ($p in @('data\hinos-v3.json', 'data\dicionario\pt_BR.dic', 'data\dicionario\pt_BR.aff')) {
    if (-not (Test-Path -LiteralPath (Join-Path $Root $p) -PathType Leaf)) {
        Fail "Arquivo $p nao encontrado. Ele faz parte do repositorio: restaure com 'git checkout -- $($p.Replace('\','/'))'."
    }
}

# 3. Build
$blog = Join-Path $DevDir 'revisar-letras-build.log'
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

# 4. Revisao (primeiro plano). Caminhos relativos a raiz.
$javaArgs = @(
    '-Dstdout.encoding=UTF-8', '-Dfile.encoding=UTF-8',
    '-Dloader.main=com.adbelem43.harpa.importer.review.ReviewCli',
    '-cp', $jar.FullName, 'org.springframework.boot.loader.launch.PropertiesLauncher',
    '--fonte=data/hinos-v3.json', '--correcoes=data/correcoes.json', '--formas=data/formas-antigas.txt',
    '--dicionario=data/dicionario', '--trabalho=.dev', "--hinos=$Hinos"
)
if ($Confianca) { $javaArgs += "--confianca=$Confianca" }
if ($Categoria) { $javaArgs += "--categoria=$Categoria" }
if ($SoIncorporar) { $javaArgs += '--so-incorporar' }

[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
& $java @javaArgs
exit $LASTEXITCODE

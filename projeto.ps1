param([ValidateSet('servico','tela','compilar')][string]$Acao)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

if ($Acao -eq 'tela') {
    $url = 'http://127.0.0.1:8081/'
    Write-Host "Abrindo interface web em $url"
    Start-Process $url
    exit 0
}

# Localiza o JDK no JAVA_HOME, no PATH ou entre os JDKs instalados pelo IntelliJ.
$pastas = @()
if ($env:JAVA_HOME) { $pastas += (Join-Path $env:JAVA_HOME 'bin') }
$noPath = Get-Command javac.exe -ErrorAction SilentlyContinue
if ($noPath) { $pastas += (Split-Path $noPath.Source) }
$jdks = Join-Path $env:USERPROFILE '.jdks'
if (Test-Path $jdks) {
    $pastas += @(Get-ChildItem $jdks -Directory | Sort-Object LastWriteTime -Descending | ForEach-Object { Join-Path $_.FullName 'bin' })
}
$bin = $null
foreach ($pasta in $pastas) {
    $compilador = Join-Path $pasta 'javac.exe'
    if ((Test-Path $compilador) -and (Test-Path (Join-Path $pasta 'jar.exe'))) {
        $versao = & $compilador -version 2>&1 | Out-String
        if ($versao -match 'javac (\d+)' -and [int]$Matches[1] -ge 17) { $bin = $pasta; break }
    }
}
if (-not $bin) { throw 'Instale um JDK 17 ou superior e configure JAVA_HOME.' }

if ($Acao -eq 'compilar') {
    $classes = Join-Path ([System.IO.Path]::GetTempPath()) ('biblioteca-build-' + [guid]::NewGuid())
    New-Item -ItemType Directory -Path $classes | Out-Null
    New-Item -ItemType Directory -Force -Path 'dist' | Out-Null
    $fontes = @(Get-ChildItem -Recurse -File 'src' -Filter '*.java' | ForEach-Object FullName)
    & (Join-Path $bin 'javac.exe') --release 17 -encoding UTF-8 -cp 'lib/gson-2.13.2.jar' -d $classes @fontes
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    $manifesto = Join-Path $classes 'catalogo.mf'
    @('Manifest-Version: 1.0', 'Main-Class: catalogo.CatalogoApplication', 'Class-Path: ../lib/gson-2.13.2.jar', '') | Set-Content -Encoding ASCII $manifesto
    & (Join-Path $bin 'jar.exe') --create --file 'dist/catalogo.jar' --manifest $manifesto -C $classes 'catalogo' -C $classes 'api' -C $classes 'model/Livro.class'
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    Write-Host 'Compilado. O servico esta em dist/catalogo.jar.'
} else {
    & (Join-Path $bin 'java.exe') -jar 'dist/catalogo.jar'
    exit $LASTEXITCODE
}


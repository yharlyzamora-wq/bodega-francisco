
$ErrorActionPreference = "Stop"

$raiz = Split-Path -Parent $PSScriptRoot
$origen = Join-Path $raiz "data\bodega_apf3.mv.db"
$destino = Join-Path $raiz "backups"

if (-not (Test-Path $origen)) {
    throw "No se encontro la base de datos H2."
}

$h2 = Get-ChildItem "$HOME\.m2\repository\com\h2database\h2" `
    -Recurse -Filter "h2-*.jar" |
    Where-Object { $_.Name -match '^h2-\d+(\.\d+)+\.jar$' } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1

if (-not $h2) {
    throw "No se encontro la biblioteca H2."
}

New-Item -ItemType Directory -Path $destino -Force | Out-Null

$fecha = Get-Date -Format "yyyy-MM-dd_HHmmss"
$id = [Guid]::NewGuid().ToString("N").Substring(0,8)
$archivo = Join-Path $destino "backup_${fecha}_${id}.zip"

Write-Host "=== RESPALDO MANUAL H2 ===" -ForegroundColor Cyan

& java -cp $h2.FullName org.h2.tools.Backup `
    -file $archivo `
    -dir (Join-Path $raiz "data") `
    -db bodega_apf3

if ($LASTEXITCODE -ne 0 -or -not (Test-Path $archivo)) {
    Remove-Item $archivo -ErrorAction SilentlyContinue
    throw "No se pudo completar el respaldo."
}

Write-Host "Respaldo generado correctamente." -ForegroundColor Green
Get-Item $archivo | Select-Object Name, Length, LastWriteTime


param(
    [string]$Archivo
)

$ErrorActionPreference = "Stop"

$raiz = Split-Path -Parent $PSScriptRoot
$backups = Join-Path $raiz "backups"

if (-not $Archivo) {
    $ultimo = Get-ChildItem $backups -Filter "backup_*.zip" |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1

    if (-not $ultimo) {
        throw "No existen respaldos disponibles."
    }

    $Archivo = $ultimo.FullName
}

$Archivo = (Resolve-Path $Archivo).Path

$fecha = Get-Date -Format "yyyy-MM-dd_HHmmss"
$id = [Guid]::NewGuid().ToString("N").Substring(0,8)
$destino = Join-Path $backups "restauracion_${fecha}_${id}"

$h2 = Get-ChildItem "$HOME\.m2\repository\com\h2database\h2" `
    -Recurse -Filter "h2-*.jar" |
    Where-Object { $_.Name -match '^h2-\d+(\.\d+)+\.jar$' } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1

if (-not $h2) {
    throw "No se encontro la biblioteca H2."
}

New-Item -ItemType Directory -Path $destino | Out-Null

Write-Host "=== RESTAURACION DE PRUEBA ===" -ForegroundColor Cyan

& java -cp $h2.FullName org.h2.tools.Restore `
    -file $Archivo `
    -dir $destino

if ($LASTEXITCODE -ne 0) {
    throw "Error durante la restauracion."
}

$db = Join-Path $destino "bodega_apf3"

if (-not (Test-Path "$db.mv.db")) {
    throw "No se encontro la base de datos restaurada."
}

Write-Host "Verificando datos recuperados..." -ForegroundColor Cyan

& java -cp $h2.FullName org.h2.tools.Shell `
    -url "jdbc:h2:file:$db;IFEXISTS=TRUE" `
    -user sa `
    -password '""' `
    -sql "SHOW TABLES; SELECT COUNT(*) AS PRODUCTOS_RECUPERADOS FROM PRODUCTO;"
if ($LASTEXITCODE -ne 0) {
    throw "No se pudo verificar la base restaurada."
}

Write-Host "Restauracion finalizada." -ForegroundColor Green
Write-Host "Destino: $destino"
Write-Host "La base de datos original no fue modificada."

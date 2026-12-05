
$ErrorActionPreference = "Stop"

$raiz = Split-Path -Parent $PSScriptRoot
$backups = Join-Path $raiz "backups"
$limite = (Get-Date).AddDays(-30)

Write-Host "=== MANTENIMIENTO PREVENTIVO ===" -ForegroundColor Cyan

& "$PSScriptRoot\backup.ps1"

$antiguos = @(Get-ChildItem $backups -File | Where-Object {
    $_.Name -match '^backup_\d{4}-\d{2}-\d{2}_\d{6}_[a-f0-9]{8}\.zip$' -and
    $_.LastWriteTime -lt $limite
})

foreach ($archivo in $antiguos) {
    Remove-Item -LiteralPath $archivo.FullName
    Write-Host "Eliminado: $($archivo.Name)"
}

Write-Host "Respaldos antiguos eliminados: $($antiguos.Count)"
Write-Host "Mantenimiento completado." -ForegroundColor Green

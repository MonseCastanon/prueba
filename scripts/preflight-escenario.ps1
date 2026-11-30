#requires -Version 5.1
<#
.SYNOPSIS
  Verificación previa al ensayo del escenario de evaluación (FASE 9).
.DESCRIPTION
  Comprueba, sin imprimir valores secretos, que el entorno local está listo para la demostración:
  variables obligatorias en .env (solo nombres), herramientas instaladas y servicios en ejecución.
#>
$ErrorActionPreference = 'Continue'
$raiz = Split-Path -Parent $PSScriptRoot
$fallos = 0

function Test-Item([string]$nombre, [bool]$ok, [string]$detalle = '') {
    if ($ok) { Write-Host ("[ OK ] {0}" -f $nombre) -ForegroundColor Green }
    else { Write-Host ("[FALTA] {0} {1}" -f $nombre, $detalle) -ForegroundColor Red; $script:fallos++ }
}

Write-Host '--- Herramientas ---'
foreach ($cmd in 'java', 'node', 'npm', 'flutter', 'docker') {
    Test-Item $cmd ([bool](Get-Command $cmd -ErrorAction SilentlyContinue))
}
Test-Item 'sonar-scanner (opcional para el panel SonarQube)' ([bool](Get-Command sonar-scanner -ErrorAction SilentlyContinue))

Write-Host '--- Variables en .env (solo se valida su presencia) ---'
$envPath = Join-Path $raiz '.env'
$definidas = @{}
if (Test-Path $envPath) {
    Get-Content $envPath | ForEach-Object {
        if ($_ -match '^\s*([A-Za-z0-9_.]+)\s*=\s*(.+?)\s*$') { $definidas[$Matches[1]] = $true }
    }
}
Test-Item '.env existe' (Test-Path $envPath)
foreach ($clave in 'DB_URL', 'DB_USERNAME', 'DB_PASSWORD', 'MONGO_URI', 'JWT_SECRET',
                   'MAIL_USERNAME', 'MAIL_PASSWORD', 'GESTOPAGO_PASSWORD', 'GESTOPAGO_AES_SECRET_KEY') {
    Test-Item $clave ($definidas.ContainsKey($clave))
}

Write-Host '--- Servicios en ejecución ---'
function Test-Puerto([int]$puerto) {
    try { return (Test-NetConnection -ComputerName localhost -Port $puerto -WarningAction SilentlyContinue).TcpTestSucceeded }
    catch { return $false }
}
Test-Item 'Backend Spring Boot (8080)' (Test-Puerto 8080) '-> ./gradlew bootRun'
Test-Item 'Web Vite (5173)' (Test-Puerto 5173) '-> npm run dev --prefix web'
Test-Item 'PostgreSQL (5432)' (Test-Puerto 5432) '-> docker compose up -d postgres'
Test-Item 'SonarQube (9000)' (Test-Puerto 9000) '-> docker compose up -d sonarqube'

try {
    $salud = Invoke-RestMethod -Uri 'http://localhost:8080/actuator/health' -TimeoutSec 5
    Test-Item 'Actuator health = UP' ($salud.status -eq 'UP')
} catch { Test-Item 'Actuator health = UP' $false '(backend no responde)' }

if ($fallos -gt 0) { Write-Host "`n$fallos requisito(s) pendiente(s)." -ForegroundColor Yellow; exit 1 }
Write-Host "`nEntorno listo para el ensayo." -ForegroundColor Green

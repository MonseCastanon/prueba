#requires -Version 5.1
<#
.SYNOPSIS
  Auditoría completa en un solo paso (FASE 8): Backend + Web + Móvil.
.DESCRIPTION
  Ejecuta pruebas, genera los reportes de cobertura consolidados y valida el umbral >= 80 %:
    Backend : build/reports/jacoco/test/jacocoTestReport.xml
    Web     : web/coverage/lcov.info
    Mobile  : mobile/coverage/lcov.info
  Con -ConSonar publica además los tres proyectos en SonarQube (requiere SONAR_TOKEN y sonar-scanner).
#>
param(
    [switch]$ConSonar,
    [double]$UmbralCobertura = 80
)

$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot

function Invoke-Paso([string]$nombre, [scriptblock]$accion) {
    Write-Host "`n=== $nombre ===" -ForegroundColor Cyan
    & $accion
    if ($LASTEXITCODE -ne 0) { throw "Falló el paso: $nombre (código $LASTEXITCODE)" }
}

function Get-CoberturaLcov([string]$ruta) {
    $lf = 0; $lh = 0
    foreach ($linea in Get-Content $ruta) {
        if ($linea -match '^LF:(\d+)') { $lf += [int]$Matches[1] }
        if ($linea -match '^LH:(\d+)') { $lh += [int]$Matches[1] }
    }
    if ($lf -eq 0) { throw "El reporte $ruta no contiene líneas instrumentadas" }
    return [math]::Round(($lh / $lf) * 100, 2)
}

Push-Location $raiz
try {
    Invoke-Paso 'Backend: pruebas + JaCoCo + umbral' { & .\gradlew.bat auditoria --console=plain }

    Push-Location (Join-Path $raiz 'web')
    try { Invoke-Paso 'Web: lint + build + pruebas con cobertura' { npm run audit:full } } finally { Pop-Location }

    Push-Location (Join-Path $raiz 'mobile')
    try {
        Invoke-Paso 'Mobile: flutter analyze' { flutter analyze }
        Invoke-Paso 'Mobile: flutter test --coverage' { flutter test --coverage }
    } finally { Pop-Location }

    $resumen = [ordered]@{
        'Web'    = Get-CoberturaLcov (Join-Path $raiz 'web/coverage/lcov.info')
        'Mobile' = Get-CoberturaLcov (Join-Path $raiz 'mobile/coverage/lcov.info')
    }
    Write-Host "`n=== Cobertura de líneas ===" -ForegroundColor Cyan
    $resumen.GetEnumerator() | ForEach-Object { Write-Host ("{0,-8} {1,6}%" -f $_.Key, $_.Value) }
    Write-Host 'Backend  (umbral validado por jacocoTestCoverageVerification)'

    $fallidos = $resumen.GetEnumerator() | Where-Object { $_.Value -lt $UmbralCobertura }
    if ($fallidos) { throw "Cobertura inferior a $UmbralCobertura% en: $(($fallidos | ForEach-Object Key) -join ', ')" }

    if ($ConSonar) {
        if (-not $env:SONAR_TOKEN) { throw 'Defina la variable de entorno SONAR_TOKEN antes de usar -ConSonar' }
        Invoke-Paso 'SonarQube: core-project'      { & .\gradlew.bat sonar --console=plain }
        Push-Location (Join-Path $raiz 'web')
        try { Invoke-Paso 'SonarQube: ecommerce-web' { npm run sonar } } finally { Pop-Location }
        Push-Location (Join-Path $raiz 'mobile')
        try {
            Invoke-Paso 'SonarQube: ecommerce-mobile' {
                sonar-scanner "-Dsonar.host.url=http://localhost:9000" "-Dsonar.projectKey=ecommerce-mobile"
            }
        } finally { Pop-Location }
    }

    Write-Host "`nAUDITORÍA COMPLETADA SIN ERRORES" -ForegroundColor Green
} finally {
    Pop-Location
}

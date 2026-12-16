# Caso C7 - Descubrimiento, balanceo, health y rutas publicadas (Windows PowerShell 5.1+ / 7)
# Uso: .\verificar-c7.ps1   (opcional: -BaseGateway, -Eureka, -WebUrl)
param(
  [string]$BaseGateway = "http://localhost:18080",
  [string]$Eureka      = "http://localhost:8761",
  [string]$WebUrl      = "http://localhost:8081/sistema-pedidos"
)
$script:pass = 0; $script:fail = 0

function Get-Code([string]$Url, [string]$Method = "GET", [string]$Body = $null) {
  try {
    $p = @{ Uri = $Url; Method = $Method; UseBasicParsing = $true; TimeoutSec = 8 }
    if ($Body) { $p.Body = $Body; $p.ContentType = "application/json" }
    return [int](Invoke-WebRequest @p).StatusCode
  } catch {
    if ($_.Exception.Response) { return [int]$_.Exception.Response.StatusCode } else { return 0 }
  }
}
function Check([string]$Desc, [int]$Expected, [int]$Got) {
  if ($Expected -eq $Got) { Write-Host "PASS  $Desc (esperado $Expected, obtenido $Got)" -ForegroundColor Green; $script:pass++ }
  else { Write-Host "FAIL  $Desc (esperado $Expected, obtenido $Got)" -ForegroundColor Red; $script:fail++ }
}

Write-Host "== 1. Eureka: instancias UP =="
try {
  $apps = (Invoke-RestMethod -Uri "$Eureka/eureka/apps" -Headers @{Accept="application/json"} -TimeoutSec 8).applications.application
  foreach ($n in "API-GATEWAY","PEDIDOS-SERVICE","PEDIDOS-REPORTES-SERVICE") {
    $a = $apps | Where-Object { $_.name -eq $n }
    $up = @($a.instance | Where-Object { $_.status -eq "UP" }).Count
    if ($up -ge 1) { Write-Host "PASS  $n registrado, instancias UP: $up" -ForegroundColor Green; $script:pass++ }
    else { Write-Host "FAIL  $n sin instancias UP" -ForegroundColor Red; $script:fail++ }
  }
} catch { Write-Host "FAIL  No se pudo consultar Eureka en $Eureka" -ForegroundColor Red; $script:fail++ }

Write-Host "== 2. Actuator health (5 apps Spring) =="
Check "discovery-server /actuator/health" 200 (Get-Code "$Eureka/actuator/health")
Check "api-gateway /actuator/health"      200 (Get-Code "$BaseGateway/actuator/health")
Check "pedidos-service /actuator/health"  200 (Get-Code "http://localhost:8085/actuator/health")
Check "reportes /actuator/health"         200 (Get-Code "http://localhost:8083/pedidos-reportes-service/actuator/health")
Check "web-client /actuator/health"       200 (Get-Code "$WebUrl/actuator/health")

Write-Host "== 3. Rutas publicadas por el Gateway =="
Check "GET catalogo (publica)"               200 (Get-Code "$BaseGateway/api/v1/inventario/productos")
Check "GET stock por codigo (publica)"       200 (Get-Code "$BaseGateway/api/v1/inventario/productos/codigo/LAP-001/stock")
Check "POST reserva NO publicada"            404 (Get-Code "$BaseGateway/api/v1/inventario/productos/1/reservas" "POST" '{"cantidad":1}')
Check "POST reserva por codigo NO publicada" 404 (Get-Code "$BaseGateway/api/v1/inventario/productos/codigo/LAP-001/reservas" "POST" '{"cantidad":1}')
Check "GET interno de revisiones NO publico" 404 (Get-Code "$BaseGateway/api/v1/pedidos/revisiones?estado=REVISADO")
Check "GET reportes/revisiones (rewrite)"    200 (Get-Code "$BaseGateway/api/v1/reportes/revisiones")
Check "GET reportes/estadisticas/revisiones" 200 (Get-Code "$BaseGateway/api/v1/reportes/estadisticas/revisiones")
Check "GET reportes/resumen (ruta previa)"   200 (Get-Code "$BaseGateway/api/v1/reportes/resumen")
Check "GET /api/v1/pedidos (ruta previa)"    200 (Get-Code "$BaseGateway/api/v1/pedidos")

Write-Host ""; Write-Host "RESULTADO C7: $($script:pass) PASS / $($script:fail) FAIL"
if ($script:fail -gt 0) { exit 1 }

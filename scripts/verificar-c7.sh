#!/usr/bin/env bash
# Caso C7 - Descubrimiento, balanceo, health y rutas publicadas.
# Uso: ./verificar-c7.sh   (opcional: BASE_GATEWAY, EUREKA, WEB_URL)
BASE_GATEWAY="${BASE_GATEWAY:-http://localhost:18080}"
EUREKA="${EUREKA:-http://localhost:8761}"
WEB_URL="${WEB_URL:-http://localhost:8081/sistema-pedidos}"
PASS=0; FAIL=0
code() { curl -s -o /dev/null -m 8 -w "%{http_code}" "$@" 2>/dev/null || echo 000; }
check() { # descripcion esperado obtenido
  if [ "$2" = "$3" ]; then echo "PASS  $1 (esperado $2, obtenido $3)"; PASS=$((PASS+1));
  else echo "FAIL  $1 (esperado $2, obtenido $3)"; FAIL=$((FAIL+1)); fi; }

echo "== 1. Eureka: instancias UP =="
APPS=$(curl -s -m 8 -H "Accept: application/json" "$EUREKA/eureka/apps" || true)
for app in API-GATEWAY PEDIDOS-SERVICE PEDIDOS-REPORTES-SERVICE; do
  if echo "$APPS" | tr -d ' \n' | grep -q "\"name\":\"$app\""; then
    UP=$(echo "$APPS" | tr -d ' \n' | grep -o "\"status\":\"UP\"" | wc -l)
    echo "PASS  $app registrado en Eureka"; PASS=$((PASS+1))
  else echo "FAIL  $app NO aparece en Eureka"; FAIL=$((FAIL+1)); fi
done
echo "      (instancias UP en total: ${UP:-0})"

echo "== 2. Actuator health (5 apps Spring) =="
check "discovery-server /actuator/health" 200 "$(code "$EUREKA/actuator/health")"
check "api-gateway /actuator/health"       200 "$(code "$BASE_GATEWAY/actuator/health")"
check "pedidos-service /actuator/health"   200 "$(code http://localhost:8085/actuator/health)"
check "reportes /actuator/health"          200 "$(code http://localhost:8083/pedidos-reportes-service/actuator/health)"
check "web-client /actuator/health"        200 "$(code "$WEB_URL/actuator/health")"

echo "== 3. Rutas publicadas por el Gateway =="
check "GET catalogo (publica)"             200 "$(code "$BASE_GATEWAY/api/v1/inventario/productos")"
check "GET stock por codigo (publica)"     200 "$(code "$BASE_GATEWAY/api/v1/inventario/productos/codigo/LAP-001/stock")"
check "POST reserva NO publicada"          404 "$(code -X POST -H 'Content-Type: application/json' -d '{"cantidad":1}' "$BASE_GATEWAY/api/v1/inventario/productos/1/reservas")"
check "POST reserva por codigo NO publicada" 404 "$(code -X POST -H 'Content-Type: application/json' -d '{"cantidad":1}' "$BASE_GATEWAY/api/v1/inventario/productos/codigo/LAP-001/reservas")"
check "GET interno de revisiones NO publico" 404 "$(code "$BASE_GATEWAY/api/v1/pedidos/revisiones?estado=REVISADO")"
check "GET reportes/revisiones (rewrite)"  200 "$(code "$BASE_GATEWAY/api/v1/reportes/revisiones")"
check "GET reportes/estadisticas/revisiones" 200 "$(code "$BASE_GATEWAY/api/v1/reportes/estadisticas/revisiones")"
check "GET reportes/resumen (ruta previa)" 200 "$(code "$BASE_GATEWAY/api/v1/reportes/resumen")"
check "GET /api/v1/pedidos (ruta previa)"  200 "$(code "$BASE_GATEWAY/api/v1/pedidos")"

echo; echo "RESULTADO C7: $PASS PASS / $FAIL FAIL"
[ "$FAIL" -eq 0 ]

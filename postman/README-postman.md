# Postman · Evaluación Integral NRC 4622

Colección automatizada del punto 3.6: **18 solicitudes y 52 aserciones** (el mínimo es 8). Todas van por el Gateway con `baseGateway=http://localhost:18080`. Las únicas consultas directas a servicios son los health de diagnóstico de C7.

## Archivos

| Archivo | Responsable | Qué contiene |
|---|---|---|
| `partes/integrante-2-registro.postman_collection.json` | Integrante 2 | C1: registro de pedido con stock antes/después, más un pedido de control que queda PENDIENTE |
| `partes/integrante-1-revisiones.postman_collection.json` | Integrante 1 | C2 revisión válida (201), C3 duplicado (409), C4 observación vacía (400) e ID inexistente (404) |
| `partes/integrante-4-consultas.postman_collection.json` | Integrante 4 | C4 estado inválido (400), C5 listado REVISADO/PENDIENTE y resumen |
| `partes/integrante-5-c7-extra.postman_collection.json` | Integrante 5 | C7: Eureka, health de las 5 apps Spring, stock público y reserva NO publicada |
| `unir_colecciones.py` | Integrante 3 | Une las partes en el orden correcto |
| `EI-revisiones.postman_collection.json` | Integrante 3 | Colección final unida (la que se ejecuta en el Runner) |
| `EI-local.postman_environment.json` | Integrante 3 | Entorno con `baseGateway` y el resto de variables |

Para que el historial de Git muestre el aporte de cada uno, cada integrante debe hacer el commit de **su propio archivo** de `partes/`. Después, el Integrante 3 ejecuta `python unir_colecciones.py` y hace el commit de la colección unida y del entorno.

## Variables del entorno `EI-local`

| Variable | Valor | Uso |
|---|---|---|
| `baseGateway` | `http://localhost:18080` | Todas las APIs de negocio |
| `eurekaUrl` | `http://localhost:8761` | C7 Eureka |
| `pedidosUrl` | `http://localhost:8085` | C7 health |
| `reportesUrl` | `http://localhost:8083/pedidos-reportes-service` | C7 health |
| `webUrl` | `http://localhost:8081/sistema-pedidos` | C7 health |
| `productoCodigo` / `cantidad` | `TEC-001` / `1` | Datos del pedido de prueba |
| `observacionValida` | `Conforme` | Cuerpo de la revisión |
| `idInexistente` | `999999999` | C4 404 |
| `pedidoId`, `pedidoPendienteId`, `stockAntes`, `fechaRevision` | (los llena la colección) | Encadenan las solicitudes |

## Cómo se encadena (no cambiar el orden)

1. **Integrante 2** crea dos pedidos nuevos: `pedidoId` (se revisará) y `pedidoPendienteId` (queda pendiente).
2. **Integrante 1** revisa `pedidoId`, intenta duplicarlo y prueba los errores. El duplicado consulta Reportes para comprobar que la observación y la fila única no cambiaron. La observación vacía comprueba que el pedido sigue PENDIENTE (sin cambios parciales).
3. **Integrante 4** comprueba que `pedidoId` sale en REVISADO y `pedidoPendienteId` en PENDIENTE. El resumen se cruza con el listado sin filtro.
4. **Integrante 5** comprueba la infraestructura.

**Datos reiniciables:** cada corrida crea sus propios pedidos, así que se puede repetir sin limpiar MySQL. Cada corrida descuenta 2 unidades de `TEC-001`. Para restaurar el stock, ejecutar `inventario-service/database/02_reset_stock_demo.sql`.

## Ejecutar el Runner (Integrante 3)

1. En Postman: **Import**, luego `EI-revisiones.postman_collection.json` y `EI-local.postman_environment.json`.
2. Arriba a la derecha, seleccionar el entorno **EI-local**.
3. Clic derecho en la colección, luego **Run collection**, con 1 iteración y el orden por defecto, y después **Run**.
4. Hacer la captura del resumen, y con **Export Results** generar el JSON del Runner para el informe.

Alternativa por consola, que deja un reporte HTML para el informe:

```bash
npm install -g newman newman-reporter-htmlextra
newman run EI-revisiones.postman_collection.json -e EI-local.postman_environment.json \
  -r cli,htmlextra,json --reporter-htmlextra-export runner/reporte.html --reporter-json-export runner/resultado.json
```

## Backend requerido

- `pedidos-service` (Integrante 1): `POST /api/v1/pedidos/{id}/revisiones` y `GET /api/v1/pedidos/revisiones?estado=`, con la migración MySQL de `pedido.revisado` y `pedido_revision` ya ejecutada.
- `pedidos-reportes-service` (Integrante 4): `GET /api/v1/pedidos/revisiones?estado=` y `GET /api/v1/pedidos/estadisticas/revisiones`.
- `api-gateway` (Integrante 5): ruta `pedidos-revision` (ya en `main`).

`porcentajeRevisado` se valida en escala 0–100 con tolerancia ±0.01.

## Evidencia del Runner

Guardar en `postman/runner/` la captura del resumen y el JSON exportado (`Export Results`), o el reporte de Newman.

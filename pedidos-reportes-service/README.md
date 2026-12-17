# pedidos-reportes-service · Integrante 4

Puerto **8083** · context path **`/pedidos-reportes-service`** · registrado en Eureka como `PEDIDOS-REPORTES-SERVICE`.

## Qué se agregó en la Evaluación Integral

Dos consultas nuevas de revisión. Los datos se obtienen **siempre de la API de Pedidos** (RestClient). Reportes **no lee** las tablas `pedido.revisado` ni `pedido_revision` de MySQL.

| Ruta interna (Reportes) | Ruta pública (Gateway 18080) | Respuestas |
|---|---|---|
| `GET /pedidos-reportes-service/api/v1/pedidos/revisiones?estado=PENDIENTE\|REVISADO` | `GET /api/v1/reportes/revisiones?estado=…` | 200 · 400 (estado inválido) · 503 (Pedidos no disponible) |
| `GET /pedidos-reportes-service/api/v1/pedidos/estadisticas/revisiones` | `GET /api/v1/reportes/estadisticas/revisiones` | 200 · 503 |

Sin `estado`, el listado devuelve todos los pedidos.

### Ejemplos

`GET /api/v1/reportes/revisiones?estado=REVISADO` → 200

```json
[
  { "pedidoId": 12, "cliente": "Ana Torres", "productoCodigo": "TEC-001", "total": 240.00,
    "revisado": true, "observacion": "Conforme", "fechaRevision": "2026-12-16T10:30:00" }
]
```

En los pedidos `PENDIENTE`, `observacion` y `fechaRevision` vienen en `null`.

`GET /api/v1/reportes/estadisticas/revisiones` → 200

```json
{ "totalPedidos": 3, "totalRevisados": 1, "totalPendientes": 2, "porcentajeRevisado": 33.33 }
```

`porcentajeRevisado` está en escala 0–100, con 2 decimales (HALF_UP). Si no hay pedidos, es **0**.

`GET /api/v1/reportes/revisiones?estado=XYZ` → 400 (ProblemDetail)

```json
{ "type": "about:blank", "title": "Estado de revisión inválido", "status": 400,
  "detail": "Estado inválido: 'XYZ'. Valores permitidos: PENDIENTE o REVISADO." }
```

Si Pedidos está caído → 503, con un mensaje genérico y sin trazas técnicas.

## Archivos nuevos o modificados

| Archivo | Qué hace |
|---|---|
| `client/PedidosRevisionClient.java` | Interfaz del cliente hacia Pedidos |
| `client/PedidosRevisionRestClient.java` | RestClient; resuelve `lb://pedidos-service` con Eureka o usa una URL directa; traduce errores a 400/503; sin reintentos |
| `client/dto/RevisionPedidoDto.java` | DTO propio de Reportes (no se comparten clases con Pedidos) |
| `config/PedidosHttpConfig.java` | Timeouts de conexión y de lectura |
| `service/RevisionReporteService.java` | Valida el estado; calcula el resumen desde el listado sin filtro |
| `controller/RevisionReporteController.java` | Las dos rutas nuevas |
| `controller/dto/EstadisticasRevisionDto.java` | DTO del resumen |
| `exception/EstadoRevisionInvalidoException.java`, `PedidosNoDisponibleException.java` | Errores 400 y 503 |
| `exception/ApiExceptionHandler.java` *(modificado)* | Handlers 400 y 503 en ProblemDetail |
| `application.properties` *(modificado)* | `pedidos.api.*` |

## Compatibilidad con las rutas previas

No se cambió ninguna ruta existente: `/api/v1/pedidos`, `/{id}`, `/estadisticas/resumen`, `/estadisticas/productos` y `/api/v1/orders`. Las rutas nuevas son literales (`/revisiones`, `/estadisticas/revisiones`), así que Spring las prioriza sobre `/{id}` y no hay conflicto. Las lecturas históricas por JDBC a MySQL se mantienen como deuda documentada.

## Configuración

```properties
pedidos.api.base-url=${PEDIDOS_URL:lb://pedidos-service}
pedidos.api.connect-timeout-ms=2000
pedidos.api.read-timeout-ms=3000
```

- `lb://pedidos-service` toma una instancia UP desde Eureka (la ruta normal).
- `PEDIDOS_URL=http://localhost:8085` sirve para diagnóstico sin Eureka.

## Pruebas Java

No necesitan MySQL ni Eureka: usan Mockito, MockMvc y MockRestServiceServer.

| Clase | Qué verifica |
|---|---|
| `revision/RevisionReporteServiceTest` | Porcentaje 0 sin pedidos · 33.33 % con 1 de 3 · estado inválido sin llamar a Pedidos · normalización del estado |
| `revision/RevisionReporteControllerTest` | 400 por estado inválido · 200 con el DTO del contrato · 503 si Pedidos no responde · resumen en 0 sin pedidos |
| `revision/PedidosRevisionRestClientTest` | URL y JSON correctos · 5xx → 503 · conexión caída → 503 · 400 → estado inválido · `lb://` sin instancias → 503 |

```bash
./mvnw test -Dtest="RevisionReporte*Test,PedidosRevisionRestClientTest"
```

En Windows: `mvnw.cmd test -Dtest="RevisionReporte*Test,PedidosRevisionRestClientTest"`

Para correr además `PedidosReportesServiceApplicationTests` (el contexto completo de la base), MySQL tiene que estar activo, porque usa la configuración real.

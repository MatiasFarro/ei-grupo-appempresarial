# Evaluación Integral — Sistema de Pedidos distribuido (Grupo XX · NRC 4622)

**Curso:** Desarrollo de Aplicaciones Empresariales Avanzado · ISIL · 2026-20
**Objetivo:** evolucionar el Sistema de Pedidos hacia una solución de **revisión distribuida de pedidos** con Spring Boot, Jakarta EE, Eureka, API Gateway, Actuator, clientes HTTP y pruebas reproducibles.

> Completar antes de entregar: `XX` (número de grupo), URLs, hashes y nombres de integrantes (secciones 1 y 11).

## 1. Repositorio y trazabilidad

| Dato | Valor |
|---|---|
| Repositorio del grupo | `https://github.com/<usuario>/<repo>` *(acceso concedido al docente)* |
| Repositorio de origen | https://github.com/carnol1989/isil-2026-ii.git |
| Rama base S15 | `feature/sistema-pedidos-microservicios` |
| **Rama evaluada** | `feature/ei-grupo-XX` |
| Hash inicial (ZIP del docente) | `<hash del commit inicial>` |
| Hash final | `<hash del último commit>` |
| Video de sustentación (≤ 10 min) | `<URL pública / no listada>` |

Cómo dejar el historial identificable:

```bash
git init && git add . && git commit -m "chore: commit inicial con los 6 ZIP del docente (S15)"
git rev-parse HEAD                      # -> hash inicial
git checkout -b feature/ei-grupo-XX     # rama evaluada
# cada integrante trabaja en su rama y abre PR hacia feature/ei-grupo-XX:
#   feat/i1-pedidos-revision, feat/i2-inventario, feat/i3-web-postman,
#   feat/i4-reportes, feat/i5-infra-docs
git rev-parse HEAD                      # -> hash final (después del último merge)
```

Convención de commits: `feat(gateway): …`, `test(pedidos): …`, `docs: …`. Cada commit debe llevar el autor real de quien lo hizo.

## 2. Estructura del repositorio (seis proyectos)

```text
/
├── discovery-server/            Eureka Server                      (Integrante 5)
├── api-gateway/                 Spring Cloud Gateway MVC           (Integrante 5)
├── pedidos-service/             Spring Boot · MySQL · revisión     (Integrante 1)
├── inventario-service/          Jakarta EE · WildFly · SQL Server  (Integrante 2)
├── pedidos-web-client/          Spring MVC + JSP · seguridad       (Integrante 3)
├── pedidos-reportes-service/    Spring Boot · RestClient           (Integrante 4)
├── postman/                     colección, entorno y resultado del Runner
├── docs/diagramas/              arquitectura inicial y final
├── scripts/                     verificar-c7.ps1 / verificar-c7.sh
└── README.md
```

## 3. Requisitos y versiones

| Herramienta | Versión |
|---|---|
| JDK | 21 |
| Maven | wrapper incluido (`mvnw`, Maven 3.10.2) |
| Spring Boot | 4.1.1 |
| Spring Cloud | 2025.1.5 (Gateway Server WebMVC, Netflix Eureka, LoadBalancer) |
| Jakarta EE / servidor | Jakarta EE 11 · WildFly 41 |
| Bases de datos | MySQL (`pedidosdb`) · SQL Server Express 2025 |
| Pruebas manuales | Postman (colección + entorno + Runner) |

Fuera de alcance (solo análisis de riesgos, no implementación): .NET, Azure, Docker, Kubernetes, Kafka, Saga/Outbox, OAuth/JWT y registro de Jakarta en Eureka.

## 4. Puertos, rutas base y propiedad de datos

| Proyecto | Puerto | Context path | En Eureka | Datos |
|---|---|---|---|---|
| discovery-server | 8761 | `/` | — (es el servidor) | — |
| api-gateway | **18080** | `/` | Sí | Sin datos ni reglas de negocio |
| pedidos-service | 8085 | `/` | Sí | **MySQL `pedidosdb`** (escritura) |
| pedidos-reportes-service | 8083 | `/pedidos-reportes-service` | Sí | MySQL (lecturas históricas JDBC = deuda documentada) + API de Pedidos |
| inventario-service | 8082 (WildFly, offset 2) | `/inventario-service` | No | **SQL Server** |
| pedidos-web-client | 8081 | `/sistema-pedidos` | No | Ninguna; todo vía Gateway |

## 5. Variables de entorno (sin secretos en el repositorio)

| Variable | Usada por | Valor por defecto |
|---|---|---|
| `EUREKA_URL` | gateway, pedidos, reportes | `http://localhost:8761/eureka/` |
| `INVENTARIO_ORIGIN` | api-gateway | `http://localhost:8082` |
| `INVENTARIO_URL` | pedidos-service | `http://localhost:8082/inventario-service/api/inventario` |
| `GATEWAY_URL` | pedidos-web-client | `http://localhost:18080` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | pedidos, reportes | MySQL local `pedidosdb` (credenciales de laboratorio) |
| `PEDIDOS_OPERADOR_PASSWORD`, `PEDIDOS_CONSULTA_PASSWORD` | pedidos-web-client | credenciales de laboratorio |

En el equipo propio, definir `DB_PASSWORD` y las contraseñas de la Web como variables de entorno y **no** subirlas a Git. Los timeouts de los clientes HTTP (`*.connect-timeout-ms`, `*.read-timeout-ms`) están en cada `application.properties`.

## 6. Orden de arranque

`bases de datos → Inventario y Eureka → Pedidos y Reportes → Gateway → Web`

1. **MySQL y SQL Server** activos. Ejecutar los scripts (ver sección 7).
2. **inventario-service** (WildFly, 8082):
   ```bash
   cd inventario-service && mvn clean wildfly:run
   ```
3. **discovery-server** (8761):
   ```bash
   cd discovery-server && ./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
   ```
   Dashboard: http://localhost:8761
4. **pedidos-service** (8085) y **pedidos-reportes-service** (8083), cada uno en su terminal:
   ```bash
   cd pedidos-service && ./mvnw spring-boot:run
   cd pedidos-reportes-service && ./mvnw spring-boot:run
   ```
5. **api-gateway** (18080):
   ```bash
   cd api-gateway && ./mvnw spring-boot:run
   ```
   Esperar ~30 s a que el Gateway descargue el registro de Eureka antes de probar rutas `lb://`.
6. **pedidos-web-client** (8081): `cd pedidos-web-client && ./mvnw spring-boot:run` → http://localhost:8081/sistema-pedidos

## 7. Scripts SQL

| Motor | Script | Propietario |
|---|---|---|
| SQL Server | `inventario-service/database/01_crear_inventario.sql`, `02_reset_stock_demo.sql`, `03_agregar_precio_catalogo.sql` | Integrante 2 |
| MySQL | `pedidos-service/database/<migración de revisión>.sql` (`pedido.revisado`, tabla `pedido_revision`) | Integrante 1 |

`02_reset_stock_demo.sql` deja el stock en un estado conocido antes de cada corrida de Postman/C1.

## 8. Gateway: rutas publicadas

Todas las rutas de negocio entran por `http://localhost:18080`. El Gateway solo enruta; no contiene reglas de negocio.

| Id de ruta | Método y ruta pública | Destino |
|---|---|---|
| `pedidos` *(previa)* | `GET, POST /api/v1/pedidos` | `lb://pedidos-service` |
| **`pedidos-revision`** *(nueva)* | `POST /api/v1/pedidos/{id}/revisiones` | `lb://pedidos-service` |
| `reportes` *(previa + nuevas)* | `GET /api/v1/reportes/**` | `lb://pedidos-reportes-service`, `RewritePath` → `/pedidos-reportes-service/api/v1/pedidos/**` |
| `inventario-productos` | `GET /api/v1/inventario/productos` | `${INVENTARIO_ORIGIN}` → `/inventario-service/api/inventario/productos` |
| `inventario-stock` | `GET /api/v1/inventario/productos/codigo/{codigo}/stock` | `${INVENTARIO_ORIGIN}` → `/inventario-service/api/inventario/productos/codigo/{codigo}/stock` |

Equivalencias del rewrite de Reportes:

| Pública (Gateway) | Interna (Reportes) |
|---|---|
| `GET /api/v1/reportes/revisiones?estado=PENDIENTE` | `/pedidos-reportes-service/api/v1/pedidos/revisiones?estado=PENDIENTE` |
| `GET /api/v1/reportes/estadisticas/revisiones` | `/pedidos-reportes-service/api/v1/pedidos/estadisticas/revisiones` |
| `GET /api/v1/reportes/resumen` *(previa)* | `/pedidos-reportes-service/api/v1/pedidos/resumen` |

**Deliberadamente NO publicado:** `POST …/inventario/productos/{id}/reservas` (y su variante por código) y `GET /api/v1/pedidos/revisiones` (lectura interna que usa Reportes). Una solicitud a esas rutas por el Gateway devuelve **404**. Pedidos reserva stock hablando directo con Inventario.

## 9. Balanceo y descubrimiento (Eureka + LoadBalancer)

Registrados: `API-GATEWAY`, `PEDIDOS-SERVICE`, `PEDIDOS-REPORTES-SERVICE` (Inventario y Web quedan fuera). El Gateway resuelve `lb://…` con Spring Cloud LoadBalancer (round-robin). Reintentos del balanceador desactivados (`spring.cloud.loadbalancer.retry.enabled=false`) para no repetir POST.

Demostración de balanceo con una segunda instancia de Pedidos:

```bash
cd pedidos-service
./mvnw spring-boot:run -Dspring-boot.run.arguments="--server.port=8086"
```

En el dashboard aparecen dos instancias UP de `PEDIDOS-SERVICE`. Repetir `GET http://localhost:18080/api/v1/pedidos` y observar en los logs cómo se alternan 8085/8086. Al detener una, desaparece del dashboard en pocos segundos (la autopreservación de Eureka está desactivada **solo para laboratorio**) y el Gateway sigue respondiendo con la otra.

## 10. Actuator y verificación C7

Endpoints expuestos en las cinco aplicaciones Spring: `health`, `info`, `metrics` (`show-details=never`).

| Aplicación | URL de health |
|---|---|
| discovery-server | http://localhost:8761/actuator/health |
| api-gateway | http://localhost:18080/actuator/health |
| pedidos-service | http://localhost:8085/actuator/health |
| pedidos-reportes-service | http://localhost:8083/pedidos-reportes-service/actuator/health |
| pedidos-web-client | http://localhost:8081/sistema-pedidos/actuator/health |

Verificación automática del caso **C7** (Eureka, 5 health, rutas publicadas y no publicadas):

```powershell
.\scripts\verificar-c7.ps1
```
```bash
./scripts/verificar-c7.sh
```

Copiar la salida (PASS/FAIL) y capturas del dashboard de Eureka al informe.

## 11. Ejemplos JSON

Crear pedido (previo): `POST /api/v1/pedidos` → 201
Revisar pedido: `POST /api/v1/pedidos/{id}/revisiones`

```json
{ "observacion": "Conforme" }
```
```json
{ "pedidoId": 12, "revisado": true, "observacion": "Conforme", "fechaRevision": "2026-12-15T10:30:00" }
```

| Caso | Respuesta |
|---|---|
| Revisión válida | 201 |
| Observación vacía / ID inválido | 400 |
| ID inexistente | 404 |
| Pedido ya revisado | 409 |
| `GET /api/v1/reportes/revisiones?estado=XYZ` | 400 |
| Pedidos caído | 503 desde Reportes |

`GET /api/v1/reportes/estadisticas/revisiones`:

```json
{ "totalPedidos": 10, "totalRevisados": 4, "totalPendientes": 6, "porcentajeRevisado": 40.0 }
```

*(Ajustar los ejemplos a los DTO finales de los Integrantes 1 y 4 antes de entregar.)*

## 12. Pruebas

| Tipo | Cómo ejecutar |
|---|---|
| Java (Spring) | `./mvnw test` en `pedidos-service`, `pedidos-reportes-service`, `pedidos-web-client` (y los demás proyectos Spring modificados) |
| Postman | Importar `postman/*.postman_collection.json` y `postman/*.postman_environment.json`; `baseGateway=http://localhost:18080`; ejecutar el Runner (≥ 8 solicitudes con aserciones) |
| Infraestructura (C7) | `scripts/verificar-c7.ps1` |

Usar solo datos de prueba. Reiniciar stock y datos antes de cada corrida del Runner.

## 13. Consistencia MySQL ↔ SQL Server (resumen)

Si Inventario confirma la reserva (SQL Server) y luego falla el guardado en MySQL, `@Transactional` **no** revierte la llamada HTTP remota: queda stock reservado sin pedido. El POST de reserva y el de revisión **no se reintentan** tras un timeout porque no son idempotentes. Mitigación a futuro (no implementada): compensación/Saga, Outbox o reserva idempotente con clave. Detalle en el informe (análisis del Integrante 2).

## 14. Limitaciones conocidas

- Implementación académica para entorno local; sin OAuth/JWT. Las APIs no deben exponerse fuera del laboratorio.
- Reportes mantiene lecturas históricas por JDBC directo a MySQL (deuda documentada); solo las consultas nuevas de revisión usan la API de Pedidos.
- `logging.level.org.springframework.cloud.gateway=DEBUG` está activo en el Gateway para diagnóstico; bajar a `INFO` fuera de las pruebas.
- Inventario y Web no se registran en Eureka; el Gateway llega a Inventario por URL fija (`INVENTARIO_ORIGIN`).
- Eureka en modo standalone, sin autopreservación (solo laboratorio).

## 15. Responsables

| Integrante | Proyecto(s) |
|---|---|
| 1 | pedidos-service |
| 2 | inventario-service |
| 3 | pedidos-web-client + Postman |
| 4 | pedidos-reportes-service |
| 5 | discovery-server, api-gateway, README, informe PDF |

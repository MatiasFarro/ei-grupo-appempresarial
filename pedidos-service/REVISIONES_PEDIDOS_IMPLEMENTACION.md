# Implementación de revisiones de pedidos

## Cambios incluidos

- `Pedido.revisado`: nueva propiedad persistida en la columna `revisado`.
- `PedidoOperacionJdbcRepository`: actualización condicional, inserción de revisión y consulta de pedidos con filtros.
- `RevisionPedidoService`: validación y transacción local con `@Transactional`.
- `RevisionPedidoController`: endpoints POST y GET.
- `PedidoApiAdvice`: respuestas HTTP 404 y 409 para pedido inexistente y revisión duplicada.
- DTOs para solicitudes y respuestas.

## Migración de base de datos

Antes de iniciar la aplicación, seleccionar la base `pedidosdb` y ejecutar una sola vez:

`sql/01_migracion_revision_pedidos.sql`

La migración agrega `pedido.revisado` con valor inicial `FALSE` y crea `pedido_revision` con:
- FK a `pedido(id)`.
- Restricción UNIQUE sobre `pedido_id` (una revisión por pedido).
- Observación obligatoria de hasta 500 caracteres.
- Fecha de revisión con valor predeterminado actual.

La aplicación utiliza `spring.jpa.hibernate.ddl-auto=validate`; por ello, no creará la columna automáticamente. La migración debe ejecutarse antes de iniciar.

## Contratos

### Registrar revisión

`POST /api/v1/pedidos/{id}/revisiones`

Body:

```json
{
  "observacion": "Conforme"
}
```

Respuesta 201:

```json
{
  "pedidoId": 12,
  "revisado": true,
  "observacion": "Conforme",
  "fechaRevision": "2026-12-15T12:30:00"
}
```

Errores:
- 400: ID no positivo u observación vacía / mayor a 500 caracteres.
- 404: el pedido no existe.
- 409: el pedido ya fue revisado.

### Consultar revisiones

`GET /api/v1/pedidos/revisiones`

Parámetro opcional `estado`:
- `PENDIENTE`
- `REVISADO`
- omitido: todos los pedidos.

Respuesta: lista con `pedidoId`, `cliente`, `productoCodigo`, `total`, `revisado`, `observacion` y `fechaRevision`.

Un pedido pendiente no tiene observación ni fecha de revisión, por lo que esos campos se devuelven como `null`.

## Garantía transaccional

El servicio ejecuta primero una actualización condicional:

`UPDATE pedido SET revisado = TRUE WHERE id = ? AND revisado = FALSE`

Después inserta el registro en `pedido_revision`. Ambas operaciones usan el mismo `JdbcTemplate` y el gestor de transacciones Spring configurado por Spring Boot. Si la inserción falla, la excepción sale del método y Spring revierte la actualización. La condición y la restricción UNIQUE protegen contra revisiones duplicadas concurrentes.

## Verificación pendiente

Ejecutar `mvn clean package` en el entorno local del equipo, después de aplicar la migración. La compilación no pudo verificarse en este entorno de preparación porque Maven Wrapper no pudo descargar Maven desde Maven Central.

## Sesión 3: pruebas automatizadas añadidas

Se añadieron pruebas en `src/test/java`:

- `RevisionPedidoServiceIntegrationTest`: usa H2 y el contexto Spring para comprobar un commit real de la revisión y un rollback real. El rollback se fuerza mediante una restricción CHECK de la tabla de prueba que rechaza una observación especial, después de que el servicio haya ejecutado el UPDATE del pedido.
- `RevisionPedidoControllerTest`: usa MockMvc para comprobar que una segunda revisión del mismo pedido devuelve HTTP 409.

Ejecutar con `./mvnw test` (Windows: `mvnw.cmd test`). Estas pruebas usan una base H2 en memoria y no requieren MySQL para los escenarios automatizados. La migración SQL de producción sigue siendo para MySQL.

# Integración de Inventario — C1

Base: proyectos oficiales S15. Se conserva la implementación Java de catálogo, stock y reserva. Se incorpora configuración local y pruebas Postman de registro integrado.

El fragmento de propiedades de Pedidos reemplaza las dos propiedades homónimas existentes; se conserva la URL configurable y la desactivación de reintentos del balanceador. La integración requiere coordinación con el propietario de pedidos-service.

## Consistencia

Inventario utiliza una transacción local JTA y Pedidos persiste en MySQL. Si la reserva se confirma y falla la escritura en MySQL, el stock queda descontado sin pedido registrado. Una transacción local no revierte una llamada HTTP remota. Ante timeout no se reintenta automáticamente el POST; corresponde verificar el resultado y reconciliar los datos. No se implementa compensación distribuida.

## Verificación C1

La colección Postman y su entorno permiten consultar stock inicial, registrar un pedido y comprobar el descuento. Los scripts de verificación permiten contrastar los datos en MySQL y SQL Server. Estado de validación: pendiente de ejecución integrada; no se incluyen resultados ni evidencias de ejecución.

## Contrato HTTP

Pedidos consume directamente `inventario.api.base-url` (por defecto `http://localhost:8082/inventario-service/api/inventario`). El cliente base usa RestClient y SimpleClientHttpRequestFactory con tiempos de conexión y lectura configurables. La reserva no se publica en Gateway. El fragmento de propiedades se integra con el responsable de Pedidos; no sustituye su proyecto.

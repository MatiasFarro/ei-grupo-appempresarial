---
title: "Evaluación Integral — Sistema de Pedidos distribuido"
subtitle: "Desarrollo de Aplicaciones Empresariales Avanzado · NRC 4622 · Periodo 2026-20"
---

**Docente:** _<nombre del docente>_
**Grupo:** XX

# 1. Integrantes

| Apellidos y nombres (orden alfabético) | % participación | Correo |
|---|---|---|
| | | |
| | | |
| | | |
| | | |
| | | |

La participación declarada suma 100 %.

# 2. Datos de entrega

| Dato | Valor |
|---|---|
| Repositorio | |
| Rama evaluada | feature/ei-grupo-XX |
| Hash inicial / final | |
| Video (≤ 10 min) | |

# 3. Objetivo y continuidad PA1–PA4

*(Redactar: PA1 edición/eliminación, PA2 anulación trazable, PA3 consulta y supervisión, PA4 revisión y trazabilidad → migrada a pedidos-service.)*

# 4. Arquitectura

## 4.1 Arquitectura inicial (S15)

![Arquitectura inicial](../docs/diagramas/arquitectura-inicial.png){width=100%}

## 4.2 Arquitectura final (EI)

![Arquitectura final](../docs/diagramas/arquitectura-final.png){width=100%}

## 4.3 Puertos, propiedad de datos y flujos

| Proyecto | Puerto / context | Eureka | Datos |
|---|---|---|---|
| discovery-server | 8761 | — | — |
| api-gateway | 18080 | Sí | — |
| pedidos-service | 8085 | Sí | MySQL (escritura) |
| pedidos-reportes-service | 8083 /pedidos-reportes-service | Sí | MySQL (deuda JDBC) + API Pedidos |
| inventario-service | 8082 /inventario-service | No | SQL Server |
| pedidos-web-client | 8081 /sistema-pedidos | No | — |

# 5. Resumen de cambios por proyecto

| Proyecto | Cambios | Responsable |
|---|---|---|
| pedidos-service | Migración, Service + Repository JDBC, `@Transactional`, endpoints de revisión | Integrante 1 |
| inventario-service | Catálogo/stock/reserva, cliente HTTP desde Pedidos | Integrante 2 |
| pedidos-web-client | JSP de supervisión, PRG, CSRF; Postman | Integrante 3 |
| pedidos-reportes-service | Consultas de revisión con RestClient, 503 | Integrante 4 |
| api-gateway | Ruta `pedidos-revision` (POST); se conservan rutas previas, rewrite de Reportes y GET de inventario; reserva no publicada | Integrante 5 |
| discovery-server | Autopreservación desactivada y evicción de 5 s (solo laboratorio) | Integrante 5 |

# 6. Contratos REST

*(Solicitud/respuesta real de cada endpoint: POST revisión 201/400/404/409; GET interno revisiones; GET reportes/revisiones; GET estadísticas.)*

# 7. Matriz de casos C1–C7

| Caso | Esperado | Observado | PASS/FAIL | Evidencia |
|---|---|---|---|---|
| C1 Registro integrado | 201; ID/total en MySQL; stock antes/después | | | |
| C2 Revisión válida | 201; bandera y fila única; JSP y Reportes | | | |
| C3 Revisión duplicada | 409; sin cambios | | | |
| C4 Validaciones | 400 / 404 / 400; sin cambios parciales | | | |
| C5 Contrato de consulta | 200; filtros, totales y porcentaje | | | |
| C6 Rollback local | Estado inicial conservado; sin fila nueva | | | |
| C7 Descubrimiento y balanceo | 3 apps UP; 5 health 200; stock público; reserva 404 | | | |

## 7.1 Evidencia C7 (Integrante 5)

- Captura del dashboard de Eureka con `API-GATEWAY`, `PEDIDOS-SERVICE`, `PEDIDOS-REPORTES-SERVICE` en UP.
- Salida de `scripts/verificar-c7.ps1`.
- Captura de dos instancias de Pedidos (8085 y 8086) y balanceo en logs.
- Capturas de `/actuator/health` de las cinco aplicaciones Spring.

# 8. Resultados automatizados

*(Runner de Postman ≥ 8 solicitudes; salida de `mvn test` por proyecto.)*

# 9. Análisis de consistencia MySQL ↔ SQL Server

*(Texto del Integrante 2: reserva confirmada y falla MySQL; `@Transactional` no cubre HTTP; sin reintento automático de POST.)*

# 10. Matriz individual

| Integrante | Tarea | Archivos / rutas | Commit / PR | Prueba | Minuto del video |
|---|---|---|---|---|---|
| 1 | | | | | |
| 2 | | | | | |
| 3 | | | | | |
| 4 | | | | | |
| 5 | Gateway, Eureka, README, informe | `api-gateway/src/main/resources/application.yml`; `discovery-server/src/main/resources/application.properties`; `README.md`; `scripts/verificar-c7.*` | | `verificar-c7` | |

# 11. Conclusiones y limitaciones

*(Ver sección 14 del README.)*

# 12. Referencias (APA)

Spring. (s. f.). *Spring Cloud Gateway Server WebMVC reference*. https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway-server-webmvc.html

Spring. (s. f.). *Spring Cloud Netflix reference: Eureka*. https://docs.spring.io/spring-cloud-netflix/reference/spring-cloud-netflix.html

Spring. (s. f.). *Spring Boot Actuator*. https://docs.spring.io/spring-boot/reference/actuator/index.html

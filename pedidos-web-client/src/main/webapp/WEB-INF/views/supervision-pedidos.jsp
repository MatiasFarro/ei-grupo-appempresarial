<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<!doctype html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Supervisión de pedidos - ISIL</title>
    <c:url var="cssUrl" value="/assets/css/app.css"/>
    <link rel="stylesheet" href="${cssUrl}">
    <style>
        .metricas { display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 12px; margin: 12px 0 20px; }
        .metrica { border: 1px solid #d6dde6; border-radius: 10px; padding: 12px 14px; }
        .metrica strong { display: block; font-size: 1.6rem; }
        .estado { display: inline-block; padding: 2px 10px; border-radius: 999px; font-size: .85rem; font-weight: 600; }
        .estado.revisado { background: #dcfce7; color: #166534; }
        .estado.pendiente { background: #fef3c7; color: #92400e; }
        .form-revisar { display: flex; gap: 6px; }
        .form-revisar input { flex: 1; min-width: 140px; }
        .filtros { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 12px; }
    </style>
</head>
<body>
<div class="contenedor">
    <header class="cabecera">
        <div>
            <p class="eyebrow">Supervisión · vía API Gateway</p>
            <h1>Supervisión de pedidos</h1>
            <p class="subtitulo">Revise los pedidos pendientes. La revisión se registra en pedidos-service y no modifica el stock.</p>
        </div>
        <div class="acciones-cabecera">
            <c:url var="pedidosUrl" value="/pedidos"/>
            <a href="${pedidosUrl}" class="boton-link boton-link-secundario">Pedidos</a>
            <c:url var="logoutUrl" value="/logout"/>
            <form method="post" action="${logoutUrl}">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                <button type="submit">Cerrar sesión</button>
            </form>
        </div>
    </header>

    <section class="tarjeta">
        <c:if test="${not empty error}">
            <div class="alerta error" role="alert"><c:out value="${error}"/></div>
        </c:if>
        <c:if test="${not empty exito}">
            <div class="alerta exito" role="status"><c:out value="${exito}"/></div>
        </c:if>

        <h2>Resumen de revisiones</h2>
        <div class="metricas">
            <div class="metrica"><span>Total de pedidos</span><strong><c:out value="${resumen.totalPedidos}"/></strong></div>
            <div class="metrica"><span>Revisados</span><strong><c:out value="${resumen.totalRevisados}"/></strong></div>
            <div class="metrica"><span>Pendientes</span><strong><c:out value="${resumen.totalPendientes}"/></strong></div>
            <div class="metrica"><span>% revisado</span>
                <strong><fmt:formatNumber value="${resumen.porcentajeRevisado}" minFractionDigits="1" maxFractionDigits="2"/> %</strong></div>
        </div>

        <h2>Pedidos</h2>
        <c:url var="todosUrl" value="/supervision/pedidos"/>
        <c:url var="pendientesUrl" value="/supervision/pedidos"><c:param name="estado" value="PENDIENTE"/></c:url>
        <c:url var="revisadosUrl" value="/supervision/pedidos"><c:param name="estado" value="REVISADO"/></c:url>
        <div class="filtros">
            <a class="boton-link ${empty estado ? 'boton-link-primario' : 'boton-link-secundario'}" href="${todosUrl}">Todos</a>
            <a class="boton-link ${estado eq 'PENDIENTE' ? 'boton-link-primario' : 'boton-link-secundario'}" href="${pendientesUrl}">Pendientes</a>
            <a class="boton-link ${estado eq 'REVISADO' ? 'boton-link-primario' : 'boton-link-secundario'}" href="${revisadosUrl}">Revisados</a>
        </div>

        <c:choose>
            <c:when test="${empty revisiones}">
                <p class="sin-datos">No hay pedidos para mostrar con este filtro.</p>
            </c:when>
            <c:otherwise>
                <div class="tabla-scroll">
                    <table>
                        <thead>
                        <tr>
                            <th>Estado</th><th>Pedido</th><th>Cliente</th><th>Producto</th>
                            <th>Total</th><th>Observación / Acción</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="r" items="${revisiones}">
                            <tr>
                                <td>
                                    <span class="estado ${r.revisado ? 'revisado' : 'pendiente'}">${r.revisado ? 'Revisado' : 'Pendiente'}</span>
                                </td>
                                <td>#<c:out value="${r.pedidoId}"/></td>
                                <td><c:out value="${r.cliente}"/></td>
                                <td><c:out value="${r.productoCodigo}"/></td>
                                <td>S/ <fmt:formatNumber value="${r.total}" minFractionDigits="2" maxFractionDigits="2"/></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${r.revisado}">
                                            <c:out value="${r.observacion}"/>
                                            <small>(<c:out value="${r.fechaRevisionTexto}"/>)</small>
                                        </c:when>
                                        <c:when test="${puedeRevisar}">
                                            <c:url var="revisarUrl" value="/supervision/pedidos/${r.pedidoId}/revisar"/>
                                            <form method="post" action="${revisarUrl}" class="form-revisar">
                                                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
                                                <input name="observacion" required placeholder="Observación"
                                                       aria-label="Observación del pedido ${r.pedidoId}"
                                                       value="${r.pedidoId eq pedidoConError ? fn:escapeXml(observacionIngresada) : ''}">
                                                <button type="submit">Revisar</button>
                                            </form>
                                        </c:when>
                                        <c:otherwise>—</c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</div>
</body>
</html>

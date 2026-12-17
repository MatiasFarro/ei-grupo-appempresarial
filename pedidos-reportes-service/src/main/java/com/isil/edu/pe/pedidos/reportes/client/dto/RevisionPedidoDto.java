package com.isil.edu.pe.pedidos.reportes.client.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO propio de Reportes para el contrato GET /api/v1/pedidos/revisiones de pedidos-service.
 * No se comparten entidades ni clases entre proyectos: solo el JSON.
 */
public record RevisionPedidoDto(Long pedidoId, String cliente, String productoCodigo, BigDecimal total,
                                boolean revisado, String observacion, LocalDateTime fechaRevision) {
}

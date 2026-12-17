package com.isil.pe.service.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Datos de consulta de una revisión de pedido. */
public record RevisionPedidoDto(
    Long pedidoId,
    String cliente,
    String productoCodigo,
    BigDecimal total,
    boolean revisado,
    String observacion,
    LocalDateTime fechaRevision) {
}

package com.isil.edu.pe.spedidos.controller.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import lombok.Getter;
import lombok.Setter;

/** Fila de supervisión: GET /api/v1/reportes/revisiones (vía Gateway). */
@Getter
@Setter
public class RevisionPedidoDto {

  private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

  private Long pedidoId;
  private String cliente;
  private String productoCodigo;
  private BigDecimal total;
  private boolean revisado;
  private String observacion;        // null mientras esté pendiente
  private LocalDateTime fechaRevision; // null mientras esté pendiente

  /** Getter para la JSP: formatea la fecha o devuelve vacío si no hay revisión. */
  public String getFechaRevisionTexto() {
    return fechaRevision == null ? "" : fechaRevision.format(FORMATO);
  }
}

package com.isil.edu.pe.spedidos.controller.dto;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** Resumen: GET /api/v1/reportes/estadisticas/revisiones (vía Gateway). */
@Getter
@Setter
public class ResumenRevisionDto {
  private long totalPedidos;
  private long totalRevisados;
  private long totalPendientes;
  private BigDecimal porcentajeRevisado;
}

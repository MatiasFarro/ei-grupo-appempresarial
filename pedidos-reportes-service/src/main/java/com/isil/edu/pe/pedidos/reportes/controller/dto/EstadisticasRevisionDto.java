package com.isil.edu.pe.pedidos.reportes.controller.dto;

import java.math.BigDecimal;

/** Resumen de revisiones; porcentajeRevisado en escala 0–100 con 2 decimales (0 si no hay pedidos). */
public record EstadisticasRevisionDto(long totalPedidos, long totalRevisados, long totalPendientes,
                                      BigDecimal porcentajeRevisado) {
}

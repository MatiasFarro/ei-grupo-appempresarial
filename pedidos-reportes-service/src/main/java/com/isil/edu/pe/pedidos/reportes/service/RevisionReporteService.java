package com.isil.edu.pe.pedidos.reportes.service;

import com.isil.edu.pe.pedidos.reportes.client.PedidosRevisionClient;
import com.isil.edu.pe.pedidos.reportes.client.dto.RevisionPedidoDto;
import com.isil.edu.pe.pedidos.reportes.controller.dto.EstadisticasRevisionDto;
import com.isil.edu.pe.pedidos.reportes.exception.EstadoRevisionInvalidoException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Consultas de revisión para Reportes. Los datos vienen SIEMPRE de la API de Pedidos;
 * Reportes no lee las tablas de revisión de MySQL.
 */
@Service
public class RevisionReporteService {

  private static final Set<String> ESTADOS = Set.of("PENDIENTE", "REVISADO");

  private final PedidosRevisionClient pedidosClient;

  public RevisionReporteService(PedidosRevisionClient pedidosClient) {
    this.pedidosClient = pedidosClient;
  }

  public List<RevisionPedidoDto> listar(String estado) {
    return pedidosClient.listarRevisiones(normalizar(estado));
  }

  public EstadisticasRevisionDto estadisticas() {
    List<RevisionPedidoDto> todos = pedidosClient.listarRevisiones(null);
    long total = todos.size();
    long revisados = todos.stream().filter(RevisionPedidoDto::revisado).count();
    BigDecimal porcentaje = total == 0
        ? BigDecimal.ZERO
        : BigDecimal.valueOf(revisados * 100L).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    return new EstadisticasRevisionDto(total, revisados, total - revisados, porcentaje);
  }

  /** Se valida aquí para responder 400 aunque Pedidos no esté disponible. */
  private String normalizar(String estado) {
    if (estado == null || estado.isBlank()) {
      return null;
    }
    String valor = estado.trim().toUpperCase();
    if (!ESTADOS.contains(valor)) {
      throw new EstadoRevisionInvalidoException(estado);
    }
    return valor;
  }
}

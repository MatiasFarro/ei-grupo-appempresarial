package com.isil.edu.pe.pedidos.reportes.revision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.isil.edu.pe.pedidos.reportes.client.PedidosRevisionClient;
import com.isil.edu.pe.pedidos.reportes.client.dto.RevisionPedidoDto;
import com.isil.edu.pe.pedidos.reportes.controller.dto.EstadisticasRevisionDto;
import com.isil.edu.pe.pedidos.reportes.exception.EstadoRevisionInvalidoException;
import com.isil.edu.pe.pedidos.reportes.service.RevisionReporteService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Reglas del servicio de Reportes con el cliente HTTP simulado (sin red ni base de datos). */
class RevisionReporteServiceTest {

  private PedidosRevisionClient client;
  private RevisionReporteService service;

  @BeforeEach
  void setUp() {
    client = mock(PedidosRevisionClient.class);
    service = new RevisionReporteService(client);
  }

  @Test
  @DisplayName("Resumen sin pedidos: totales en 0 y porcentajeRevisado en 0 (sin división por cero)")
  void resumenSinPedidosDevuelvePorcentajeCero() {
    when(client.listarRevisiones(null)).thenReturn(List.of());

    EstadisticasRevisionDto r = service.estadisticas();

    assertEquals(0, r.totalPedidos());
    assertEquals(0, r.totalRevisados());
    assertEquals(0, r.totalPendientes());
    assertEquals(0, BigDecimal.ZERO.compareTo(r.porcentajeRevisado()));
  }

  @Test
  @DisplayName("Resumen: 1 de 3 revisados = 33.33 % y totales consistentes")
  void resumenCalculaTotalesYPorcentaje() {
    when(client.listarRevisiones(null)).thenReturn(List.of(
        fila(1L, true), fila(2L, false), fila(3L, false)));

    EstadisticasRevisionDto r = service.estadisticas();

    assertEquals(3, r.totalPedidos());
    assertEquals(1, r.totalRevisados());
    assertEquals(2, r.totalPendientes());
    assertEquals(new BigDecimal("33.33"), r.porcentajeRevisado());
  }

  @Test
  @DisplayName("Estado inválido: lanza excepción 400 y NO llama a la API de Pedidos")
  void estadoInvalidoNoLlamaAPedidos() {
    assertThrows(EstadoRevisionInvalidoException.class, () -> service.listar("INVALIDO"));
    verifyNoInteractions(client);
  }

  @Test
  @DisplayName("Estado válido se normaliza a mayúsculas; sin estado consulta todos")
  void estadoSeNormaliza() {
    when(client.listarRevisiones("REVISADO")).thenReturn(List.of(fila(1L, true)));

    assertEquals(1, service.listar(" revisado ").size());
    verify(client).listarRevisiones("REVISADO");

    service.listar(null);
    verify(client).listarRevisiones(null);
  }

  static RevisionPedidoDto fila(long id, boolean revisado) {
    return new RevisionPedidoDto(id, "Cliente " + id, "TEC-001", new BigDecimal("120.00"), revisado,
        revisado ? "Conforme" : null, revisado ? LocalDateTime.of(2026, 12, 16, 10, 30) : null);
  }
}

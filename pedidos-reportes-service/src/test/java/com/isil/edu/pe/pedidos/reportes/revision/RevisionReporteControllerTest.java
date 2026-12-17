package com.isil.edu.pe.pedidos.reportes.revision;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.isil.edu.pe.pedidos.reportes.client.PedidosRevisionClient;
import com.isil.edu.pe.pedidos.reportes.controller.RevisionReporteController;
import com.isil.edu.pe.pedidos.reportes.exception.ApiExceptionHandler;
import com.isil.edu.pe.pedidos.reportes.exception.PedidosNoDisponibleException;
import com.isil.edu.pe.pedidos.reportes.service.RevisionReporteService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Contrato HTTP de Reportes (200, 400 y 503) con MockMvc y la API de Pedidos simulada. */
class RevisionReporteControllerTest {

  private static final String LISTADO = "/api/v1/pedidos/revisiones";
  private static final String RESUMEN = "/api/v1/pedidos/estadisticas/revisiones";

  private PedidosRevisionClient client;
  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    client = mock(PedidosRevisionClient.class);
    mvc = MockMvcBuilders
        .standaloneSetup(new RevisionReporteController(new RevisionReporteService(client)))
        .setControllerAdvice(new ApiExceptionHandler())
        .build();
  }

  @Test
  @DisplayName("GET revisiones?estado=INVALIDO responde 400 en ProblemDetail")
  void estadoInvalidoResponde400() throws Exception {
    mvc.perform(get(LISTADO).param("estado", "INVALIDO"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.title").value("Estado de revisión inválido"));
  }

  @Test
  @DisplayName("GET revisiones?estado=REVISADO responde 200 con el DTO del contrato")
  void listadoFiltradoResponde200() throws Exception {
    when(client.listarRevisiones("REVISADO"))
        .thenReturn(List.of(RevisionReporteServiceTest.fila(7L, true)));

    mvc.perform(get(LISTADO).param("estado", "REVISADO"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].pedidoId").value(7))
        .andExpect(jsonPath("$[0].cliente").value("Cliente 7"))
        .andExpect(jsonPath("$[0].productoCodigo").value("TEC-001"))
        .andExpect(jsonPath("$[0].revisado").value(true))
        .andExpect(jsonPath("$[0].observacion").value("Conforme"))
        .andExpect(jsonPath("$[0].fechaRevision").exists());
  }

  @Test
  @DisplayName("Si Pedidos no responde, el listado responde 503 sin exponer la causa técnica")
  void pedidosCaidoResponde503() throws Exception {
    when(client.listarRevisiones(any())).thenThrow(
        new PedidosNoDisponibleException("Connection refused: localhost/127.0.0.1:8085", null));

    mvc.perform(get(LISTADO))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.status").value(503))
        .andExpect(jsonPath("$.detail").value(
            "El servicio de pedidos no está disponible. Intente nuevamente en unos minutos."));
  }

  @Test
  @DisplayName("GET estadisticas/revisiones sin pedidos responde 200 con porcentajeRevisado 0")
  void resumenSinPedidosResponde200ConCero() throws Exception {
    when(client.listarRevisiones(null)).thenReturn(List.of());

    mvc.perform(get(RESUMEN))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalPedidos").value(0))
        .andExpect(jsonPath("$.totalRevisados").value(0))
        .andExpect(jsonPath("$.totalPendientes").value(0))
        .andExpect(jsonPath("$.porcentajeRevisado").value(0));
  }

  @Test
  @DisplayName("GET estadisticas/revisiones responde 503 si Pedidos no está disponible")
  void resumenPedidosCaidoResponde503() throws Exception {
    when(client.listarRevisiones(null)).thenThrow(new PedidosNoDisponibleException("timeout", null));

    mvc.perform(get(RESUMEN)).andExpect(status().isServiceUnavailable());
  }
}

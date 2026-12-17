package com.isil.edu.pe.pedidos.reportes.revision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.isil.edu.pe.pedidos.reportes.client.PedidosRevisionRestClient;
import com.isil.edu.pe.pedidos.reportes.client.dto.RevisionPedidoDto;
import com.isil.edu.pe.pedidos.reportes.exception.EstadoRevisionInvalidoException;
import com.isil.edu.pe.pedidos.reportes.exception.PedidosNoDisponibleException;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Cliente RestClient hacia Pedidos con un servidor HTTP simulado (MockRestServiceServer). */
class PedidosRevisionRestClientTest {

  private static final String BASE = "http://pedidos.test";

  private MockRestServiceServer servidor;
  private RestClient restClient;
  private ObjectProvider<LoadBalancerClient> sinLoadBalancer;

  @BeforeEach
  @SuppressWarnings("unchecked")
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    servidor = MockRestServiceServer.bindTo(builder).build();
    restClient = builder.build();
    sinLoadBalancer = mock(ObjectProvider.class);
  }

  private PedidosRevisionRestClient cliente(String baseUrl, ObjectProvider<LoadBalancerClient> lb) {
    return new PedidosRevisionRestClient(restClient, baseUrl, lb);
  }

  @Test
  @DisplayName("Consulta GET /api/v1/pedidos/revisiones?estado= y convierte el JSON al DTO")
  void listaRevisionesDesdePedidos() {
    servidor.expect(requestTo(BASE + "/api/v1/pedidos/revisiones?estado=PENDIENTE"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess("""
            [{"pedidoId":5,"cliente":"Ana","productoCodigo":"TEC-001","total":240.00,
              "revisado":false,"observacion":null,"fechaRevision":null}]
            """, MediaType.APPLICATION_JSON));

    List<RevisionPedidoDto> lista = cliente(BASE, sinLoadBalancer).listarRevisiones("PENDIENTE");

    assertEquals(1, lista.size());
    assertEquals(5L, lista.get(0).pedidoId());
    assertFalse(lista.get(0).revisado());
    assertNull(lista.get(0).observacion());
    servidor.verify();
  }

  @Test
  @DisplayName("Error 5xx de Pedidos se traduce a PedidosNoDisponibleException (503)")
  void error500SeTraduceA503() {
    servidor.expect(requestTo(BASE + "/api/v1/pedidos/revisiones")).andRespond(withServerError());

    assertThrows(PedidosNoDisponibleException.class,
        () -> cliente(BASE, sinLoadBalancer).listarRevisiones(null));
  }

  @Test
  @DisplayName("Conexión rechazada o timeout se traduce a PedidosNoDisponibleException (503)")
  void caidaDeConexionSeTraduceA503() {
    servidor.expect(requestTo(BASE + "/api/v1/pedidos/revisiones"))
        .andRespond(withException(new IOException("Connection refused")));

    assertThrows(PedidosNoDisponibleException.class,
        () -> cliente(BASE, sinLoadBalancer).listarRevisiones(null));
  }

  @Test
  @DisplayName("400 de Pedidos se traduce a EstadoRevisionInvalidoException (400)")
  void error400SeTraduceAEstadoInvalido() {
    servidor.expect(requestTo(BASE + "/api/v1/pedidos/revisiones?estado=REVISADO"))
        .andRespond(withBadRequest());

    assertThrows(EstadoRevisionInvalidoException.class,
        () -> cliente(BASE, sinLoadBalancer).listarRevisiones("REVISADO"));
  }

  @Test
  @DisplayName("lb://pedidos-service sin instancias en Eureka responde 503 sin llamar por HTTP")
  @SuppressWarnings("unchecked")
  void sinInstanciasEnEurekaResponde503() {
    LoadBalancerClient lb = mock(LoadBalancerClient.class);
    when(lb.choose("pedidos-service")).thenReturn(null);
    ObjectProvider<LoadBalancerClient> provider = mock(ObjectProvider.class);
    when(provider.getIfAvailable()).thenReturn(lb);

    assertThrows(PedidosNoDisponibleException.class,
        () -> cliente("lb://pedidos-service", provider).listarRevisiones(null));
    servidor.verify();
  }
}

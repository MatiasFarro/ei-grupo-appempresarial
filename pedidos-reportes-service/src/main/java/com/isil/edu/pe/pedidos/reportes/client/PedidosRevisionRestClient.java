package com.isil.edu.pe.pedidos.reportes.client;

import com.isil.edu.pe.pedidos.reportes.client.dto.RevisionPedidoDto;
import com.isil.edu.pe.pedidos.reportes.exception.EstadoRevisionInvalidoException;
import com.isil.edu.pe.pedidos.reportes.exception.PedidosNoDisponibleException;
import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Implementación con RestClient.
 *
 * <p>pedidos.api.base-url admite dos formas:</p>
 * <ul>
 *   <li>lb://pedidos-service → se resuelve una instancia UP en Eureka con LoadBalancerClient.</li>
 *   <li>http://localhost:8085 → URL directa (diagnóstico o sin Eureka).</li>
 * </ul>
 * No hay reintentos automáticos: ante timeout o caída se responde 503.
 */
@Component
public class PedidosRevisionRestClient implements PedidosRevisionClient {

  private static final String LB = "lb://";
  private static final String RUTA = "/api/v1/pedidos/revisiones";

  private final RestClient restClient;
  private final String baseUrl;
  private final ObjectProvider<LoadBalancerClient> loadBalancer;

  public PedidosRevisionRestClient(@Qualifier("pedidosHttpClient") RestClient restClient,
                                   @Value("${pedidos.api.base-url}") String baseUrl,
                                   ObjectProvider<LoadBalancerClient> loadBalancer) {
    this.restClient = restClient;
    this.baseUrl = baseUrl;
    this.loadBalancer = loadBalancer;
  }

  @Override
  public List<RevisionPedidoDto> listarRevisiones(String estado) {
    UriComponentsBuilder uri = UriComponentsBuilder.fromUri(resolverBase()).path(RUTA);
    if (estado != null) {
      uri.queryParam("estado", estado);
    }
    try {
      List<RevisionPedidoDto> lista = restClient.get()
          .uri(uri.build().toUri())
          .retrieve()
          .body(new ParameterizedTypeReference<List<RevisionPedidoDto>>() { });
      return lista == null ? List.of() : lista;
    } catch (RestClientResponseException e) {
      if (e.getStatusCode().value() == 400) {
        throw new EstadoRevisionInvalidoException(estado);
      }
      throw new PedidosNoDisponibleException(
          "pedidos-service respondió HTTP " + e.getStatusCode().value() + ".", e);
    } catch (ResourceAccessException e) {
      throw new PedidosNoDisponibleException(
          "pedidos-service no está disponible o excedió el tiempo de espera.", e);
    }
  }

  private URI resolverBase() {
    if (!baseUrl.startsWith(LB)) {
      return URI.create(baseUrl);
    }
    String serviceId = baseUrl.substring(LB.length());
    LoadBalancerClient lb = loadBalancer.getIfAvailable();
    ServiceInstance instancia = lb == null ? null : lb.choose(serviceId);
    if (instancia == null) {
      throw new PedidosNoDisponibleException(
          "No hay instancias de " + serviceId + " registradas en Eureka.", null);
    }
    return instancia.getUri();
  }
}

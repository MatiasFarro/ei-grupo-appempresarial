package com.isil.edu.pe.spedidos.service.impl;

import com.isil.edu.pe.spedidos.controller.dto.ResumenRevisionDto;
import com.isil.edu.pe.spedidos.controller.dto.RevisarPedidoRequest;
import com.isil.edu.pe.spedidos.controller.dto.RevisionPedidoDto;
import com.isil.edu.pe.spedidos.exception.PedidosRemotoException;
import com.isil.edu.pe.spedidos.exception.RevisionPedidoException;
import com.isil.edu.pe.spedidos.service.SupervisionRemotoService;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Todas las llamadas pasan por el Gateway (services.gateway.base-url). La Web no toca MySQL. */
@Service
public class SupervisionRemotoServiceImpl implements SupervisionRemotoService {

  private static final String MSG_NO_DISPONIBLE =
      "El servicio de supervisión no está disponible. Intente nuevamente en unos minutos.";

  private final RestClient http;

  public SupervisionRemotoServiceImpl(@Qualifier("pedidosGatewayClient") RestClient http) {
    this.http = http;
  }

  @Override
  public List<RevisionPedidoDto> listarRevisiones(String estado) {
    try {
      List<RevisionPedidoDto> respuesta = http.get()
          .uri(uri -> {
            uri.path("/api/v1/reportes/revisiones");
            if (estado != null && !estado.isBlank()) {
              uri.queryParam("estado", estado);
            }
            return uri.build();
          })
          .accept(MediaType.APPLICATION_JSON)
          .retrieve()
          .body(new ParameterizedTypeReference<List<RevisionPedidoDto>>() { });
      if (respuesta == null) {
        throw new PedidosRemotoException(MSG_NO_DISPONIBLE, null);
      }
      return respuesta;
    } catch (RestClientException e) {
      throw new PedidosRemotoException(MSG_NO_DISPONIBLE, e);
    }
  }

  @Override
  public ResumenRevisionDto obtenerResumen() {
    try {
      ResumenRevisionDto respuesta = http.get()
          .uri("/api/v1/reportes/estadisticas/revisiones")
          .accept(MediaType.APPLICATION_JSON)
          .retrieve()
          .body(ResumenRevisionDto.class);
      if (respuesta == null) {
        throw new PedidosRemotoException(MSG_NO_DISPONIBLE, null);
      }
      return respuesta;
    } catch (RestClientException e) {
      throw new PedidosRemotoException(MSG_NO_DISPONIBLE, e);
    }
  }

  @Override
  public void revisar(Long pedidoId, String observacion) {
    try {
      http.post()
          .uri("/api/v1/pedidos/{id}/revisiones", pedidoId)
          .contentType(MediaType.APPLICATION_JSON)
          .body(new RevisarPedidoRequest(observacion))
          .retrieve()
          .toBodilessEntity();
    } catch (RestClientResponseException e) {
      int codigo = e.getStatusCode().value();
      if (codigo == 400) {
        throw new RevisionPedidoException(HttpStatus.BAD_REQUEST,
            "La observación es obligatoria o no es válida.", e);
      }
      if (codigo == 404) {
        throw new RevisionPedidoException(HttpStatus.NOT_FOUND,
            "El pedido #" + pedidoId + " no existe.", e);
      }
      if (codigo == 409) {
        throw new RevisionPedidoException(HttpStatus.CONFLICT,
            "El pedido #" + pedidoId + " ya fue revisado.", e);
      }
      throw new PedidosRemotoException(
          "No se pudo confirmar la revisión. Consulte el listado antes de repetir.", e);
    } catch (RestClientException e) {
      throw new PedidosRemotoException(
          "No se pudo confirmar la revisión. Consulte el listado antes de repetir.", e);
    }
  }
}

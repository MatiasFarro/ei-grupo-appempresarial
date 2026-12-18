package com.isil.edu.pe.spedidos.service;

import com.isil.edu.pe.spedidos.controller.dto.ResumenRevisionDto;
import com.isil.edu.pe.spedidos.controller.dto.RevisionPedidoDto;
import java.util.List;

public interface SupervisionRemotoService {

  /** @param estado PENDIENTE, REVISADO o vacío (todos) */
  List<RevisionPedidoDto> listarRevisiones(String estado);

  ResumenRevisionDto obtenerResumen();

  /** Revisa un pedido por el Gateway. Lanza RevisionPedidoException (400/404/409) o PedidosRemotoException. */
  void revisar(Long pedidoId, String observacion);
}

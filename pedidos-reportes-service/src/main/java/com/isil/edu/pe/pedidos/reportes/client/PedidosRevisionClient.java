package com.isil.edu.pe.pedidos.reportes.client;

import com.isil.edu.pe.pedidos.reportes.client.dto.RevisionPedidoDto;
import java.util.List;

/** Cliente HTTP hacia pedidos-service (dueño de los datos de revisión). */
public interface PedidosRevisionClient {

  /** @param estado PENDIENTE, REVISADO o null (todos) */
  List<RevisionPedidoDto> listarRevisiones(String estado);
}

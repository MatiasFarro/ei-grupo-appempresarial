package com.isil.pe.service;

import com.isil.pe.controller.dto.RevisionCreadaResponse;
import com.isil.pe.exception.PedidoException;
import com.isil.pe.exception.PedidoNoEncontradoException;
import com.isil.pe.exception.PedidoYaRevisadoException;
import com.isil.pe.repository.PedidoOperacionJdbcRepository;
import com.isil.pe.service.dto.RevisionPedidoDto;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso de revisión. La actualización del pedido y la inserción de la
 * revisión se ejecutan en una única transacción local.
 */
@Service
public class RevisionPedidoService {

  private final PedidoOperacionJdbcRepository repository;

  public RevisionPedidoService(PedidoOperacionJdbcRepository repository) {
    this.repository = repository;
  }

  @Transactional
  public RevisionCreadaResponse revisarPedido(long pedidoId, String observacion) {
    if (pedidoId <= 0) {
      throw new PedidoException("El ID del pedido debe ser mayor que cero.");
    }
    if (observacion == null || observacion.isBlank()) {
      throw new PedidoException("La observación es obligatoria.");
    }

    String observacionLimpia = observacion.trim();
    if (observacionLimpia.length() > 500) {
      throw new PedidoException("La observación no puede superar los 500 caracteres.");
    }

    int actualizados = repository.marcarComoRevisadoSiPendiente(pedidoId);
    if (actualizados != 1) {
      if (!repository.existePedido(pedidoId)) {
        throw new PedidoNoEncontradoException("No existe el pedido con ID: " + pedidoId);
      }
      throw new PedidoYaRevisadoException("El pedido " + pedidoId + " ya fue revisado.");
    }

    try {
      repository.insertarRevision(pedidoId, observacionLimpia);
    } catch (DuplicateKeyException e) {
      // La restricción UNIQUE de pedido_revision.pedido_id protege también
      // frente a solicitudes concurrentes.
      throw new PedidoYaRevisadoException("El pedido " + pedidoId + " ya tiene una revisión.");
    }

    return new RevisionCreadaResponse(pedidoId, true, observacionLimpia, LocalDateTime.now());
  }

  @Transactional(readOnly = true)
  public List<RevisionPedidoDto> listarRevisiones(String estado) {
    String filtro = estado == null || estado.isBlank() ? null : estado.trim().toUpperCase();
    if (filtro != null && !filtro.equals("PENDIENTE") && !filtro.equals("REVISADO")) {
      throw new PedidoException("El estado debe ser PENDIENTE o REVISADO.");
    }
    return repository.listarRevisiones(filtro);
  }
}

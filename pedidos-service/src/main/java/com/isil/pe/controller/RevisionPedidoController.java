package com.isil.pe.controller;

import com.isil.pe.controller.dto.CrearRevisionRequest;
import com.isil.pe.controller.dto.RevisionCreadaResponse;
import com.isil.pe.service.RevisionPedidoService;
import com.isil.pe.service.dto.RevisionPedidoDto;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints internos para registrar y consultar revisiones de pedidos. */
@RestController
@RequestMapping("/api/v1/pedidos")
public class RevisionPedidoController {

  private final RevisionPedidoService service;

  public RevisionPedidoController(RevisionPedidoService service) {
    this.service = service;
  }

  @PostMapping("/{id}/revisiones")
  @ResponseStatus(HttpStatus.CREATED)
  public RevisionCreadaResponse revisar(
      @PathVariable long id,
      @RequestBody(required = false) CrearRevisionRequest request) {
    String observacion = request == null ? null : request.observacion();
    return service.revisarPedido(id, observacion);
  }

  @GetMapping("/revisiones")
  public List<RevisionPedidoDto> listar(@org.springframework.web.bind.annotation.RequestParam(required = false) String estado) {
    return service.listarRevisiones(estado);
  }
}

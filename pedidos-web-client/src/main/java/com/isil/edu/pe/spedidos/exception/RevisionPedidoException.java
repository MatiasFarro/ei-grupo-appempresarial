package com.isil.edu.pe.spedidos.exception;

import org.springframework.http.HttpStatus;

/** Error de negocio al revisar un pedido (400, 404 o 409) con un mensaje apto para el usuario. */
public class RevisionPedidoException extends PedidoException {

  private final HttpStatus status;

  public RevisionPedidoException(HttpStatus status, String message, Throwable cause) {
    super(message, cause);
    this.status = status;
  }

  public HttpStatus getStatus() {
    return status;
  }
}

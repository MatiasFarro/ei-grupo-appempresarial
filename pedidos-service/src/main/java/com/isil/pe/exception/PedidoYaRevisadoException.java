package com.isil.pe.exception;

/** Se produce cuando se intenta revisar nuevamente un pedido ya revisado. */
public class PedidoYaRevisadoException extends RuntimeException {
  public PedidoYaRevisadoException(String message) {
    super(message);
  }
}

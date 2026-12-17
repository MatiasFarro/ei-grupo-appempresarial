package com.isil.pe.exception;

/** Se produce cuando el pedido solicitado no existe. */
public class PedidoNoEncontradoException extends RuntimeException {
  public PedidoNoEncontradoException(String message) {
    super(message);
  }
}

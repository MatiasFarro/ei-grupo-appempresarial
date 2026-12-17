package com.isil.edu.pe.pedidos.reportes.exception;

/** La dependencia pedidos-service no respondió correctamente (HTTP 503). */
public class PedidosNoDisponibleException extends RuntimeException {

  public PedidosNoDisponibleException(String message, Throwable cause) {
    super(message, cause);
  }
}

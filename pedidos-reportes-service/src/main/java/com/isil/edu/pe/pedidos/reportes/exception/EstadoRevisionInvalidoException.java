package com.isil.edu.pe.pedidos.reportes.exception;

/** Estado de revisión fuera de PENDIENTE / REVISADO (HTTP 400). */
public class EstadoRevisionInvalidoException extends RuntimeException {

  public EstadoRevisionInvalidoException(String estado) {
    super("Estado inválido: '" + estado + "'. Valores permitidos: PENDIENTE o REVISADO.");
  }
}

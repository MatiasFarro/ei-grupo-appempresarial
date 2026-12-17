package com.isil.pe.controller.dto;

import java.time.LocalDateTime;

/** Respuesta del registro de una revisión. */
public record RevisionCreadaResponse(
    Long pedidoId,
    boolean revisado,
    String observacion,
    LocalDateTime fechaRevision) {
}

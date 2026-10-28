package com.library.demo.reserva.aplicacao.dto;

/** Entrada administrativa que identifica explicitamente obra e leitor. */
public record ReservaAdministrativaCriacaoRequest(
                Long obraId,
                Long usuarioId) {
}

package com.library.demo.reserva.dto;

/** Entrada administrativa que identifica explicitamente obra e leitor. */
public record NovaReservaAdminDTO(
                Long obraId,
                Long usuarioId) {
}

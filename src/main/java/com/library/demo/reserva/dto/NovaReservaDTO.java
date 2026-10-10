package com.library.demo.reserva.dto;

/** Entrada do leitor; o usuário é obtido da sessão e apenas a obra é enviada. */
public record NovaReservaDTO(Long obraId) {
}

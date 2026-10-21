package com.library.demo.reserva.aplicacao.dto;

/** Entrada do leitor; o usuário é obtido da sessão e apenas a obra é enviada. */
public record ReservaCriacaoRequest(Long obraId) {
}

package com.library.demo.reserva.aplicacao.dto;

import com.library.demo.reserva.dominio.StatusReserva;

/** Estado pessoal necessário ao card, sem histórico nem dados da conta. */
public record ReservaAcervoResponse(Long id, StatusReserva status, Long obraId, boolean podeCancelar) {
    public ReservaAcervoResponse(Long id, StatusReserva status, Long obraId) {
        this(id, status, obraId, status.permiteCancelamento());
    }
}

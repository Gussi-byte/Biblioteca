package com.library.demo.dto;

import java.time.LocalDateTime;

import com.library.demo.model.StatusReserva;

public record ReservaRespostaDTO(
        Long id,
        StatusReserva status,
        LocalDateTime criadoEm,
        LocalDateTime aprovadoEm,
        LocalDateTime expiraEm,
        LocalDateTime canceladoEm,
        LocalDateTime rejeitadoEm,
        LocalDateTime atendidoEm,
        Long diasRestantes,
        boolean podeCancelar,
        ObraResumo obra,
        UsuarioResumo usuario
) {
    public record ObraResumo(
            Long id,
            String titulo,
            String autor,
            String isbn,
            String capa
    ) {
    }

    public record UsuarioResumo(
            Long id,
            String nome,
            String email
    ) {
    }
}

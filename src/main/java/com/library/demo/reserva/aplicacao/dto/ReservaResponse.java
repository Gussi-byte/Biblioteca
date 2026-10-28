package com.library.demo.reserva.aplicacao.dto;

import java.time.LocalDateTime;

import com.library.demo.reserva.dominio.StatusReserva;

/**
 * Projeção de uma reserva para as interfaces, com resumos da obra e do leitor
 * e permissões já derivadas do estado atual.
 */
public record ReservaResponse(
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
                Long registroAcervoId,
                ObraResumo obra,
                UsuarioResumo usuario) {
        public record ObraResumo(
                        Long id,
                        String titulo,
                        String autor,
                        String isbn,
                        String capa) {
        }

        public record UsuarioResumo(
                        Long id,
                        String nome,
                        String email) {
        }
}

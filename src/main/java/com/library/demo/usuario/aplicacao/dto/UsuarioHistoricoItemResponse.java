package com.library.demo.usuario.aplicacao.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Evento resumido da circulação de um usuário dentro da unidade atual. */
public record UsuarioHistoricoItemResponse(
        String tipo,
        Long id,
        String titulo,
        String status,
        LocalDateTime ocorridoEm,
        LocalDate dataLimite,
        String operador,
        boolean revertido,
        boolean reversivel) {
}

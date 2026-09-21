package com.library.demo.dto;

import java.time.LocalDateTime;

import com.library.demo.model.TipoNotificacao;

public record NotificacaoRespostaDTO(

                Long id,

                TipoNotificacao tipo,

                String titulo,

                String mensagem,

                String link,

                boolean lida,

                LocalDateTime criadoEm,

                LocalDateTime lidaEm) {
}

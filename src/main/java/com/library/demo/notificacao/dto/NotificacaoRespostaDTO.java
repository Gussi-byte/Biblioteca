package com.library.demo.notificacao.dto;

import java.time.LocalDateTime;

import com.library.demo.notificacao.model.TipoNotificacao;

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

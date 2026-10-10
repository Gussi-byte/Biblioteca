package com.library.demo.notificacao.dto;

import java.time.LocalDateTime;

import com.library.demo.notificacao.modelo.TipoNotificacao;

/** Contrato de saída exibido pelo sino e pelo painel de notificações. */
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

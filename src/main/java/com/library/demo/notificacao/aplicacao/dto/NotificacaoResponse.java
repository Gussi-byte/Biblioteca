package com.library.demo.notificacao.aplicacao.dto;

import java.time.LocalDateTime;

import com.library.demo.notificacao.dominio.TipoNotificacao;

/** Contrato de saída exibido pelo sino e pelo painel de notificações. */
public record NotificacaoResponse(

                Long id,

                TipoNotificacao tipo,

                String titulo,

                String mensagem,

                String link,

                boolean lida,

                LocalDateTime criadoEm,

                LocalDateTime lidaEm) {
}

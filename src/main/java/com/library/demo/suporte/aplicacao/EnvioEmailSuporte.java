package com.library.demo.suporte.aplicacao;

import com.library.demo.suporte.aplicacao.dto.SuporteRequest;

/** Porta do envio: a aplicação não conhece credenciais nem o transporte SMTP. */
public interface EnvioEmailSuporte {
    boolean disponivel();
    void enviar(SuporteRequest dados, String protocolo);
}

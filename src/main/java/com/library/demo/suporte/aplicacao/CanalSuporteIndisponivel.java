package com.library.demo.suporte.aplicacao;

/** Falha segura: detalhes do provedor e credenciais não saem no HTTP ou diário. */
public class CanalSuporteIndisponivel extends RuntimeException {
    public CanalSuporteIndisponivel() {
        super("Não foi possível enviar sua mensagem agora. Tente novamente mais tarde.");
    }
}

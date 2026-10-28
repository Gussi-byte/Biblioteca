package com.library.demo.usuario.aplicacao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Conteúdo curto enviado por um gestor à central de notificações do usuário. */
public class UsuarioMensagemRequest {

    public static final int LIMITE_MENSAGEM = 240;

    @NotBlank(message = "Escreva uma mensagem antes de enviar.")
    @Size(
        max = LIMITE_MENSAGEM,
        message = "A mensagem deve ter no máximo 240 caracteres."
    )
    private String mensagem;

    public String getMensagem() {
        return mensagem;
    }

    public void setMensagem(String mensagem) {
        this.mensagem = mensagem;
    }
}

package com.library.demo.suporte.aplicacao.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import com.library.demo.usuario.dominio.RegrasUsuario;

/** Dados de contato informados pelo visitante; não alteram sua conta. */
public record SuporteRequest(
        @NotBlank(message = "Informe seu nome.")
        @Size(min = 2, max = 80, message = "Use entre 2 e 80 caracteres no nome.")
        @Pattern(regexp = RegrasUsuario.NOME_SEGURO_REGEX, message = "Verifique o nome informado.")
        String nome,
        @NotBlank(message = "Informe seu e-mail.")
        @Email(message = "Informe um e-mail válido.")
        @Size(max = 150, message = "Use até 150 caracteres no e-mail.")
        @Pattern(regexp = "^[^\\r\\n]+$", message = "Verifique o e-mail informado.")
        String email,
        @Size(max = 25, message = "Use até 25 caracteres no telefone.")
        String telefone,
        @NotBlank(message = "Escolha um assunto.")
        @Pattern(regexp = "DUVIDA|PROBLEMA|SUGESTAO|OUTRO", message = "Escolha um assunto válido.")
        String assunto,
        @NotBlank(message = "Descreva como podemos ajudar.")
        @Size(min = 40, max = 3000, message = "Use entre 40 e 3.000 caracteres na mensagem.")
        String mensagem) {

    /** Evita que o log de diagnóstico do conversor HTTP exponha o contato. */
    @Override
    public String toString() { return "SuporteRequest[conteudo=omitido]"; }

    public SuporteRequest {
        nome = nome == null ? "" : nome.strip();
        email = email == null ? "" : email.strip();
        telefone = telefone == null ? "" : telefone.strip();
        assunto = assunto == null ? "" : assunto.strip();
        mensagem = mensagem == null ? "" : mensagem.strip();
    }
}

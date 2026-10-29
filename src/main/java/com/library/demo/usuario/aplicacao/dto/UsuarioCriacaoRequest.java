package com.library.demo.usuario.aplicacao.dto;

import com.library.demo.usuario.dominio.RegrasUsuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Entrada do cadastro local. As anotações rejeitam dados básicos inválidos na
 * borda; as regras complementares continuam no serviço.
 */
public class UsuarioCriacaoRequest {

    @NotBlank(message = "O nome de usuário é obrigatório.")
    @Size(min = RegrasUsuario.NOME_MINIMO, max = RegrasUsuario.NOME_MAXIMO,
            message = "O nome deve possuir entre 2 e 80 caracteres.")
    @Pattern(regexp = RegrasUsuario.NOME_SEGURO_REGEX,
            message = "O nome não pode conter marcação ou caracteres de controle.")
    private String nomeUsuario;

    @NotBlank(message = "O e-mail é obrigatório.")
    @Email(message = "Informe um e-mail válido.")
    @Size(max = RegrasUsuario.EMAIL_MAXIMO,
            message = "O e-mail deve possuir no máximo 150 caracteres.")
    private String email;

    @NotBlank(message = "A senha é obrigatória.")
    @Size(min = RegrasUsuario.SENHA_MINIMA,
            message = "A senha deve possuir pelo menos 8 caracteres.")
    private String senha;

    @Pattern(
            regexp = RegrasUsuario.TELEFONE_REGEX,
            message = "Informe um telefone válido com DDD.")
    private String telefone;

    public UsuarioCriacaoRequest() {
    }

    public String getNomeUsuario() {
        return nomeUsuario;
    }

    public void setNomeUsuario(String nomeUsuario) {
        this.nomeUsuario = nomeUsuario;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }
}

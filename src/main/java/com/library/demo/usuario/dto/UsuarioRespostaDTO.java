package com.library.demo.usuario.dto;

import java.time.LocalDateTime;

/** Dados seguros do perfil, sem senha nem identificadores internos do OAuth. */
public class UsuarioRespostaDTO {

    private Long id;
    private String nomeUsuario;
    private String email;
    private String telefone;
    private String perfil;
    private Boolean ativo;
    private LocalDateTime criadoEm;

    public UsuarioRespostaDTO() {
    }

    public UsuarioRespostaDTO(
            Long id,
            String nomeUsuario,
            String email,
            String telefone,
            String perfil,
            Boolean ativo,
            LocalDateTime criadoEm
    ) {
        this.id = id;
        this.nomeUsuario = nomeUsuario;
        this.email = email;
        this.telefone = telefone;
        this.perfil = perfil;
        this.ativo = ativo;
        this.criadoEm = criadoEm;
    }

    public Long getId() {
        return id;
    }

    public String getNomeUsuario() {
        return nomeUsuario;
    }

    public String getEmail() {
        return email;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getPerfil() {
        return perfil;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}

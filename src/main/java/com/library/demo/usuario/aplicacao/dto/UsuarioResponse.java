package com.library.demo.usuario.aplicacao.dto;

import java.time.LocalDateTime;

/** Dados seguros do perfil, sem senha nem identificadores internos do OAuth. */
public class UsuarioResponse {

    private Long id;
    private String nomeUsuario;
    private String email;
    private String telefone;
    private String perfil;
    private Boolean ativo;
    private LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;
    private String fotoPerfilUrl;
    private Boolean fotoPersonalizada;
    private Boolean googleVinculado;

    public UsuarioResponse() {
    }

    public UsuarioResponse(
            Long id,
            String nomeUsuario,
            String email,
            String telefone,
            String perfil,
            Boolean ativo,
            LocalDateTime criadoEm,
            LocalDateTime atualizadoEm,
            String fotoPerfilUrl,
            Boolean fotoPersonalizada,
            Boolean googleVinculado
    ) {
        this.id = id;
        this.nomeUsuario = nomeUsuario;
        this.email = email;
        this.telefone = telefone;
        this.perfil = perfil;
        this.ativo = ativo;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
        this.fotoPerfilUrl = fotoPerfilUrl;
        this.fotoPersonalizada = fotoPersonalizada;
        this.googleVinculado = googleVinculado;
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

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public String getFotoPerfilUrl() {
        return fotoPerfilUrl;
    }

    public Boolean getFotoPersonalizada() {
        return fotoPersonalizada;
    }

    public Boolean getGoogleVinculado() {
        return googleVinculado;
    }
}

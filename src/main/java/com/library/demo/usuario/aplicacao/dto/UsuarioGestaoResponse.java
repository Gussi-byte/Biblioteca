package com.library.demo.usuario.aplicacao.dto;

import java.time.LocalDateTime;

/** Visão administrativa segura de um usuário vinculado à biblioteca atual. */
public class UsuarioGestaoResponse {

    private final Long id;
    private final String nomeUsuario;
    private final String email;
    private final String telefone;
    private final String perfil;
    private final boolean ativo;
    private final boolean contaAtiva;
    private final boolean vinculoAtivo;
    private final LocalDateTime criadoEm;
    private final LocalDateTime atualizadoEm;
    private final String fotoPerfilUrl;
    private final boolean googleVinculado;
    private final boolean podeAlterarPerfil;
    private final boolean podeAlterarStatus;
    private final boolean podeExcluir;

    public UsuarioGestaoResponse(
            Long id,
            String nomeUsuario,
            String email,
            String telefone,
            String perfil,
            boolean ativo,
            boolean contaAtiva,
            boolean vinculoAtivo,
            LocalDateTime criadoEm,
            LocalDateTime atualizadoEm,
            String fotoPerfilUrl,
            boolean googleVinculado,
            boolean podeAlterarPerfil,
            boolean podeAlterarStatus,
            boolean podeExcluir) {
        this.id = id;
        this.nomeUsuario = nomeUsuario;
        this.email = email;
        this.telefone = telefone;
        this.perfil = perfil;
        this.ativo = ativo;
        this.contaAtiva = contaAtiva;
        this.vinculoAtivo = vinculoAtivo;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
        this.fotoPerfilUrl = fotoPerfilUrl;
        this.googleVinculado = googleVinculado;
        this.podeAlterarPerfil = podeAlterarPerfil;
        this.podeAlterarStatus = podeAlterarStatus;
        this.podeExcluir = podeExcluir;
    }

    public Long getId() { return id; }
    public String getNomeUsuario() { return nomeUsuario; }
    public String getEmail() { return email; }
    public String getTelefone() { return telefone; }
    public String getPerfil() { return perfil; }
    public boolean isAtivo() { return ativo; }
    public boolean isContaAtiva() { return contaAtiva; }
    public boolean isVinculoAtivo() { return vinculoAtivo; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public LocalDateTime getAtualizadoEm() { return atualizadoEm; }
    public String getFotoPerfilUrl() { return fotoPerfilUrl; }
    public boolean isGoogleVinculado() { return googleVinculado; }
    public boolean isPodeAlterarPerfil() { return podeAlterarPerfil; }
    public boolean isPodeAlterarStatus() { return podeAlterarStatus; }
    public boolean isPodeExcluir() { return podeExcluir; }
}

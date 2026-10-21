package com.library.demo.biblioteca.dominio;

import java.time.LocalDateTime;
import java.util.Objects;

import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Perfil e estado de um usuário dentro de uma biblioteca específica. */
@Entity
@Table(
        name = "usuario_biblioteca",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_usuario_biblioteca",
                columnNames = { "usuario_id", "biblioteca_id" }))
public class VinculoUsuarioBiblioteca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biblioteca_id", nullable = false)
    private Biblioteca biblioteca;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PerfilUsuario perfil;

    @Column(nullable = false)
    private Boolean ativo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected VinculoUsuarioBiblioteca() {
        // Construtor exigido pelo JPA.
    }

    public VinculoUsuarioBiblioteca(
            Usuario usuario,
            Biblioteca biblioteca,
            PerfilUsuario perfil) {
        this.usuario = Objects.requireNonNull(usuario, "O usuário é obrigatório.");
        this.biblioteca = Objects.requireNonNull(
                biblioteca,
                "A biblioteca é obrigatória.");
        alterarPerfil(perfil);
        this.ativo = true;
    }

    public void alterarPerfil(PerfilUsuario perfil) {
        this.perfil = Objects.requireNonNull(perfil, "O perfil é obrigatório.");
    }

    public void ativar() {
        ativo = true;
    }

    public void desativar() {
        ativo = false;
    }

    @PrePersist
    protected void registrarCriacao() {
        LocalDateTime agora = LocalDateTime.now();
        criadoEm = agora;
        atualizadoEm = agora;
        if (ativo == null) {
            ativo = true;
        }
    }

    @PreUpdate
    protected void registrarAtualizacao() {
        atualizadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Biblioteca getBiblioteca() {
        return biblioteca;
    }

    public PerfilUsuario getPerfil() {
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
}

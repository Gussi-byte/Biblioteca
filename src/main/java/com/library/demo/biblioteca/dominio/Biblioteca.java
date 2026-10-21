package com.library.demo.biblioteca.dominio;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Instituição que possui acervo, usuários vinculados e configurações próprias. */
@Entity
@Table(
        name = "bibliotecas",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_biblioteca_slug",
                columnNames = "slug"))
public class Biblioteca {

    public static final String NOME_PADRAO = "Biblioteca Municipal";
    public static final String SLUG_PADRAO = "biblioteca-municipal";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, length = 100)
    private String slug;

    @Column(nullable = false)
    private Boolean ativa;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected Biblioteca() {
        // Construtor exigido pelo JPA.
    }

    public Biblioteca(String nome, String slug) {
        alterarNome(nome);
        alterarSlug(slug);
        this.ativa = true;
    }

    public void alterarNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome da biblioteca é obrigatório.");
        }

        String normalizado = nome.strip();
        if (normalizado.length() > 150) {
            throw new IllegalArgumentException(
                    "O nome da biblioteca deve possuir no máximo 150 caracteres.");
        }
        this.nome = normalizado;
    }

    public void alterarSlug(String slug) {
        if (slug == null || !slug.matches("[a-z0-9]+(?:-[a-z0-9]+)*")) {
            throw new IllegalArgumentException(
                    "O identificador da biblioteca deve usar letras minúsculas, números e hífens.");
        }
        if (slug.length() > 100) {
            throw new IllegalArgumentException(
                    "O identificador da biblioteca deve possuir no máximo 100 caracteres.");
        }
        this.slug = slug;
    }

    public void ativar() {
        ativa = true;
    }

    public void desativar() {
        ativa = false;
    }

    @PrePersist
    protected void registrarCriacao() {
        LocalDateTime agora = LocalDateTime.now();
        criadoEm = agora;
        atualizadoEm = agora;
        if (ativa == null) {
            ativa = true;
        }
    }

    @PreUpdate
    protected void registrarAtualizacao() {
        atualizadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getSlug() {
        return slug;
    }

    public Boolean getAtiva() {
        return ativa;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}

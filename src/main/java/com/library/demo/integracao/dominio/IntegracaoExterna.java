package com.library.demo.integracao.dominio;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Provedor externo conhecido e habilitado para uso pela aplicação. */
@Entity
@Table(
        name = "integracoes_externas",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_integracoes_externas_codigo",
                columnNames = "codigo"))
public class IntegracaoExterna {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private CodigoIntegracaoExterna codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoIntegracaoExterna tipo;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false)
    private Boolean ativo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected IntegracaoExterna() {
        // Construtor exigido pelo JPA.
    }

    public IntegracaoExterna(
            CodigoIntegracaoExterna codigo,
            TipoIntegracaoExterna tipo,
            String nome) {
        this.codigo = Objects.requireNonNull(
                codigo,
                "O código da integração externa é obrigatório.");
        this.tipo = Objects.requireNonNull(
                tipo,
                "O tipo da integração externa é obrigatório.");
        alterarNome(nome);
        ativo = true;
    }

    public void alterarNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome da integração externa é obrigatório.");
        }
        String normalizado = nome.strip();
        if (normalizado.length() > 120) {
            throw new IllegalArgumentException(
                    "O nome da integração externa deve possuir no máximo 120 caracteres.");
        }
        this.nome = normalizado;
    }

    public void ativar() {
        ativo = true;
    }

    public void desativar() {
        ativo = false;
    }

    public boolean estaAtiva() {
        return Boolean.TRUE.equals(ativo);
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

    public CodigoIntegracaoExterna getCodigo() {
        return codigo;
    }

    public TipoIntegracaoExterna getTipo() {
        return tipo;
    }

    public String getNome() {
        return nome;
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

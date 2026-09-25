package com.library.demo.notificacao.model;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import com.library.demo.usuario.model.Usuario;

/**
 * Mensagem persistida para um usuário. O builder garante os campos obrigatórios
 * e {@link #marcarComoLida(LocalDateTime)} torna a leitura idempotente.
 */
@Entity
@Table(name = "notificacoes", indexes = {
        @Index(name = "idx_notificacao_usuario_lida", columnList = "usuario_id,lida"),
        @Index(name = "idx_notificacao_usuario_criado_em", columnList = "usuario_id,criado_em")
})
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoNotificacao tipo;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(nullable = false, length = 500)
    private String mensagem;

    @Column(length = 255)
    private String link;

    @Column(nullable = false)
    private Boolean lida;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "lida_em")
    private LocalDateTime lidaEm;

    protected Notificacao() {
        // Construtor exigido pelo JPA.
    }

    private Notificacao(Builder builder) {

        this.usuario = Objects.requireNonNull(
                builder.usuario,
                "O usuário da notificação é obrigatório.");

        this.tipo = Objects.requireNonNull(
                builder.tipo,
                "O tipo da notificação é obrigatório.");

        this.titulo = validarTexto(
                builder.titulo,
                "O título da notificação é obrigatório.");

        this.mensagem = validarTexto(
                builder.mensagem,
                "A mensagem da notificação é obrigatória.");

        this.link = builder.link;
        this.criadoEm = builder.criadoEm;
        this.lida = false;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Callback invocado por reflexão pelo JPA antes da primeira persistência. */
    @PrePersist
    protected void prePersist() {

        if (criadoEm == null) {
            criadoEm = LocalDateTime.now();
        }

        if (lida == null) {
            lida = false;
        }
    }

    public void marcarComoLida(LocalDateTime agora) {
        // Chamadas repetidas não substituem a data da primeira leitura.
        Objects.requireNonNull(
                agora,
                "A data de leitura é obrigatória.");

        if (Boolean.TRUE.equals(lida)) {
            return;
        }

        lida = true;
        lidaEm = agora;
    }

    private static String validarTexto(
            String valor,
            String mensagem) {

        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensagem);
        }

        return valor.trim();
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public TipoNotificacao getTipo() {
        return tipo;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public String getLink() {
        return link;
    }

    public Boolean getLida() {
        return lida;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getLidaEm() {
        return lidaEm;
    }

    public static final class Builder {

        private Usuario usuario;
        private TipoNotificacao tipo;
        private String titulo;
        private String mensagem;
        private String link;
        private LocalDateTime criadoEm;

        private Builder() {
        }

        public Builder usuario(Usuario usuario) {
            this.usuario = usuario;
            return this;
        }

        public Builder tipo(TipoNotificacao tipo) {
            this.tipo = tipo;
            return this;
        }

        public Builder titulo(String titulo) {
            this.titulo = titulo;
            return this;
        }

        public Builder mensagem(String mensagem) {
            this.mensagem = mensagem;
            return this;
        }

        public Builder link(String link) {
            this.link = link;
            return this;
        }

        public Builder criadoEm(LocalDateTime criadoEm) {
            this.criadoEm = criadoEm;
            return this;
        }

        public Notificacao build() {
            return new Notificacao(this);
        }
    }
}

package com.library.demo.usuario.dominio;

import java.time.LocalDateTime;
import java.util.Objects;

import com.library.demo.biblioteca.dominio.Biblioteca;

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
import jakarta.persistence.Table;

/** Registro imutável de uma alteração administrativa sobre um vínculo. */
@Entity
@Table(name = "historico_gestao_usuarios")
public class HistoricoGestaoUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biblioteca_id", nullable = false)
    private Biblioteca biblioteca;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operador_id", nullable = false)
    private Usuario operador;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoAlteracaoGestaoUsuario tipo;

    @Column(name = "valor_anterior", nullable = false, length = 40)
    private String valorAnterior;

    @Column(name = "valor_novo", nullable = false, length = 40)
    private String valorNovo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "revertido_em")
    private LocalDateTime revertidoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "revertido_por_id")
    private Usuario revertidoPor;

    protected HistoricoGestaoUsuario() {
        // Construtor exigido pelo JPA.
    }

    public HistoricoGestaoUsuario(
            Biblioteca biblioteca,
            Usuario usuario,
            Usuario operador,
            TipoAlteracaoGestaoUsuario tipo,
            String valorAnterior,
            String valorNovo) {
        this.biblioteca = Objects.requireNonNull(biblioteca);
        this.usuario = Objects.requireNonNull(usuario);
        this.operador = Objects.requireNonNull(operador);
        this.tipo = Objects.requireNonNull(tipo);
        this.valorAnterior = exigirValor(valorAnterior);
        this.valorNovo = exigirValor(valorNovo);
    }

    @PrePersist
    void registrarCriacao() {
        if (criadoEm == null) {
            criadoEm = LocalDateTime.now();
        }
    }

    public void marcarRevertidoPor(Usuario administrador) {
        if (revertidoEm != null) {
            throw new IllegalStateException("A alteração já foi revertida.");
        }
        revertidoPor = Objects.requireNonNull(administrador);
        revertidoEm = LocalDateTime.now();
    }

    private String exigirValor(String valor) {
        if (valor == null || valor.isBlank() || valor.length() > 40) {
            throw new IllegalArgumentException("O valor auditado é inválido.");
        }
        return valor;
    }

    public Long getId() { return id; }
    public Biblioteca getBiblioteca() { return biblioteca; }
    public Usuario getUsuario() { return usuario; }
    public Usuario getOperador() { return operador; }
    public TipoAlteracaoGestaoUsuario getTipo() { return tipo; }
    public String getValorAnterior() { return valorAnterior; }
    public String getValorNovo() { return valorNovo; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public LocalDateTime getRevertidoEm() { return revertidoEm; }
    public Usuario getRevertidoPor() { return revertidoPor; }
}

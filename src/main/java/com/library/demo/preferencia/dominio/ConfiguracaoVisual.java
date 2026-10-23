package com.library.demo.preferencia.dominio;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.library.demo.biblioteca.dominio.Biblioteca;

/** Configuração visual pertencente a uma biblioteca. */
@Entity
@Table(name = "configuracao_visual")
public class ConfiguracaoVisual {

    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biblioteca_id", nullable = false)
    private Biblioteca biblioteca;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TemaBiblioteca tema;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    @Column(name = "atualizado_por", length = 180)
    private String atualizadoPor;

    @Version
    private Long versao;

    protected ConfiguracaoVisual() {
        // Construtor exigido pelo JPA.
    }

    private ConfiguracaoVisual(Biblioteca biblioteca, TemaBiblioteca tema) {
        if (biblioteca == null || biblioteca.getId() == null) {
            throw new IllegalArgumentException("A biblioteca é obrigatória.");
        }
        this.id = biblioteca.getId();
        this.biblioteca = biblioteca;
        this.tema = tema;
    }

    public static ConfiguracaoVisual padrao(Biblioteca biblioteca) {
        return new ConfiguracaoVisual(biblioteca, TemaBiblioteca.VERDE);
    }

    public void alterarTema(TemaBiblioteca novoTema, String responsavel) {
        if (novoTema == null) {
            throw new IllegalArgumentException("O tema da biblioteca é obrigatório.");
        }

        this.tema = novoTema;
        this.atualizadoPor = responsavel == null || responsavel.isBlank()
                ? null
                : responsavel.trim();
        this.atualizadoEm = LocalDateTime.now();
    }

    @PrePersist
    @PreUpdate
    protected void registrarAtualizacao() {
        atualizadoEm = LocalDateTime.now();
        if (tema == null) {
            tema = TemaBiblioteca.VERDE;
        }
    }

    public Long getId() {
        return id;
    }

    public Biblioteca getBiblioteca() {
        return biblioteca;
    }

    public TemaBiblioteca getTema() {
        return tema;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public String getAtualizadoPor() {
        return atualizadoPor;
    }

    public Long getVersao() {
        return versao;
    }
}

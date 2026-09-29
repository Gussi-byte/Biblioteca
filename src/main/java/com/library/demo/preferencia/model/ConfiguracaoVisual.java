package com.library.demo.preferencia.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Configuração visual única compartilhada por toda a biblioteca. */
@Entity
@Table(name = "configuracao_visual")
public class ConfiguracaoVisual {

    public static final Long ID_GLOBAL = 1L;

    @Id
    private Long id;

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

    private ConfiguracaoVisual(TemaBiblioteca tema) {
        this.id = ID_GLOBAL;
        this.tema = tema;
    }

    public static ConfiguracaoVisual padrao() {
        return new ConfiguracaoVisual(TemaBiblioteca.VERDE);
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

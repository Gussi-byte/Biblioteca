package com.library.demo.emprestimo.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.*;

import com.library.demo.acervo.model.Obra;
import com.library.demo.usuario.model.Usuario;

/**
 * Registra a circulação de uma obra entre a retirada e a devolução. Mantém as
 * datas operacionais e o controle de envio do lembrete de prazo.
 */
@Entity
@Table(name = "emprestimos")
public class Emprestimo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "obra_id", nullable = false)
    private Obra obra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "data_emprestimo", nullable = false)
    private LocalDate dataEmprestimo;

    @Column(name = "data_devolucao_prevista", nullable = false)
    private LocalDate dataDevolucaoPrevista;

    @Column(name = "data_devolucao_real")
    private LocalDate dataDevolucaoReal;

    @Column(columnDefinition = "TEXT")
    private String observacoes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusEmprestimo status = StatusEmprestimo.ATIVO;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "aviso_devolucao_enviado_em")
    private LocalDateTime avisoDevolucaoEnviadoEm;

    /** Garante o estado inicial e a data de criação antes da primeira gravação. */
    @PrePersist
    public void prePersist() {
        if (criadoEm == null)
            criadoEm = LocalDateTime.now();
        if (status == null)
            status = StatusEmprestimo.ATIVO;
    }

    public void registrarAvisoDevolucao(LocalDateTime agora) {
        if (agora == null) {
            throw new IllegalArgumentException(
                    "A data do aviso de devolução é obrigatória.");
        }

        if (status != StatusEmprestimo.ATIVO) {
            throw new IllegalStateException(
                    "Somente empréstimos ativos podem receber aviso de devolução.");
        }

        if (dataDevolucaoPrevista == null) {
            throw new IllegalStateException(
                    "O empréstimo não possui previsão de devolução.");
        }

        if (avisoDevolucaoEnviadoEm == null) {
            avisoDevolucaoEnviadoEm = agora;
        }
    }

    public Long getId() {
        return id;
    }

    public Obra getObra() {
        return obra;
    }

    public void setObra(Obra obra) {
        this.obra = obra;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public LocalDate getDataEmprestimo() {
        return dataEmprestimo;
    }

    public void setDataEmprestimo(LocalDate dataEmprestimo) {
        this.dataEmprestimo = dataEmprestimo;
    }

    public LocalDate getDataDevolucaoPrevista() {
        return dataDevolucaoPrevista;
    }

    public void setDataDevolucaoPrevista(LocalDate dataDevolucaoPrevista) {
        if (this.dataDevolucaoPrevista != null
                && !this.dataDevolucaoPrevista.equals(dataDevolucaoPrevista)) {
            // Uma nova data representa um novo ciclo de aviso.
            this.avisoDevolucaoEnviadoEm = null;
        }
        this.dataDevolucaoPrevista = dataDevolucaoPrevista;
    }

    public LocalDate getDataDevolucaoReal() {
        return dataDevolucaoReal;
    }

    public void setDataDevolucaoReal(LocalDate dataDevolucaoReal) {
        this.dataDevolucaoReal = dataDevolucaoReal;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public StatusEmprestimo getStatus() {
        return status;
    }

    public void setStatus(StatusEmprestimo status) {
        this.status = status;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAvisoDevolucaoEnviadoEm() {
        return avisoDevolucaoEnviadoEm;
    }
}

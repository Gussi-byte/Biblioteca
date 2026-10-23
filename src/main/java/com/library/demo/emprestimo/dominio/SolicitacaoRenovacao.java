package com.library.demo.emprestimo.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;

/**
 * Pedido auditável de extensão do prazo de um empréstimo. Os métodos de
 * domínio restringem a decisão ao estado pendente e registram quando ocorreu.
 */
@Entity
@Table(name = "solicitacoes_renovacao", indexes = {
        @Index(name = "idx_renovacao_emprestimo_status", columnList = "emprestimo_id,status") })
public class SolicitacaoRenovacao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "emprestimo_id", nullable = false)
    private Emprestimo emprestimo;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusSolicitacaoRenovacao status = StatusSolicitacaoRenovacao.PENDENTE;
    @Column(name = "solicitado_em", nullable = false, updatable = false)
    private LocalDateTime solicitadoEm;
    @Column(name = "analisado_em")
    private LocalDateTime analisadoEm;
    @Column(name = "data_devolucao_anterior")
    private LocalDate dataDevolucaoAnterior;
    @Column(name = "nova_data_devolucao")
    private LocalDate novaDataDevolucao;
    @Column(length = 500)
    private String observacao;
    @Version
    private Long version;

    protected SolicitacaoRenovacao() {
    }

    public SolicitacaoRenovacao(Emprestimo emprestimo, LocalDateTime agora) {
        this.emprestimo = emprestimo;
        this.dataDevolucaoAnterior = emprestimo.getDataDevolucaoPrevista();
        this.solicitadoEm = agora;
    }

    public Long getId() {
        return id;
    }

    public Emprestimo getEmprestimo() {
        return emprestimo;
    }

    public StatusSolicitacaoRenovacao getStatus() {
        return status;
    }

    public LocalDateTime getSolicitadoEm() {
        return solicitadoEm;
    }

    public LocalDateTime getAnalisadoEm() {
        return analisadoEm;
    }

    public LocalDate getDataDevolucaoAnterior() {
        return dataDevolucaoAnterior;
    }

    public LocalDate getNovaDataDevolucao() {
        return novaDataDevolucao;
    }

    public String getObservacao() {
        return observacao;
    }

    public void aprovar(LocalDate novaData, String observacao, LocalDateTime agora) {
        // A data anterior fica preservada para auditoria da alteração de prazo.
        exigirPendente();
        status = StatusSolicitacaoRenovacao.APROVADA;
        novaDataDevolucao = novaData;
        this.observacao = normalizarObservacao(observacao);
        analisadoEm = agora;
    }

    public void rejeitar(String motivo, LocalDateTime agora) {
        // Rejeitar encerra o pedido, mas não altera o prazo do empréstimo.
        exigirPendente();
        status = StatusSolicitacaoRenovacao.REJEITADA;
        observacao = normalizarObservacao(motivo);
        analisadoEm = agora;
    }

    private String normalizarObservacao(String valor) {
        if (valor == null || valor.isBlank())
            return null;
        String normalizado = valor.strip();
        if (normalizado.length() > 500)
            throw new IllegalArgumentException("A observação deve possuir no máximo 500 caracteres.");
        return normalizado;
    }

    private void exigirPendente() {
        if (status != StatusSolicitacaoRenovacao.PENDENTE)
            throw new ExcecaoConflitoNegocio("Solicitação já analisada.");
    }
}

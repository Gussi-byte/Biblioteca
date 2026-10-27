package com.library.demo.emprestimo.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.*;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.usuario.dominio.Usuario;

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
    @JoinColumn(name = "biblioteca_id", nullable = false)
    private Biblioteca biblioteca;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exemplar_id", nullable = false)
    private Exemplar exemplar;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registro_acervo_id", nullable = false)
    private RegistroAcervo registroAcervo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reserva_id", unique = true)
    private Reserva reservaOrigem;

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

    public void vincularAoAcervo(
            Obra obra,
            RegistroAcervo registroAcervo,
            Exemplar exemplar) {
        if (obra == null || registroAcervo == null || exemplar == null
                || obra.getBiblioteca() == null
                || registroAcervo.getBiblioteca() == null
                || registroAcervo.getObraLegada() == null
                || exemplar.getBiblioteca() == null
                || exemplar.getRegistroAcervo() == null) {
            throw new IllegalArgumentException(
                    "A obra, o registro e o exemplar do empréstimo são obrigatórios.");
        }

        if (!mesmaEntidade(obra.getBiblioteca(), registroAcervo.getBiblioteca())
                || !mesmaEntidade(registroAcervo.getBiblioteca(), exemplar.getBiblioteca())
                || !mesmaEntidade(obra, registroAcervo.getObraLegada())
                || !mesmaEntidade(registroAcervo, exemplar.getRegistroAcervo())) {
            throw new IllegalArgumentException(
                    "A obra, o registro e o exemplar devem pertencer ao mesmo acervo.");
        }

        this.obra = obra;
        this.registroAcervo = registroAcervo;
        this.exemplar = exemplar;
        this.biblioteca = registroAcervo.getBiblioteca();
    }

    private boolean mesmaEntidade(Biblioteca primeira, Biblioteca segunda) {
        return primeira == segunda || primeira.getId() != null
                && primeira.getId().equals(segunda.getId());
    }

    private boolean mesmaEntidade(RegistroAcervo primeiro, RegistroAcervo segundo) {
        return primeiro == segundo || primeiro.getId() != null
                && primeiro.getId().equals(segundo.getId());
    }

    private boolean mesmaEntidade(Obra primeira, Obra segunda) {
        return primeira == segunda || primeira.getId() != null
                && primeira.getId().equals(segunda.getId());
    }

    public Biblioteca getBiblioteca() {
        return biblioteca;
    }

    public Exemplar getExemplar() {
        return exemplar;
    }

    public RegistroAcervo getRegistroAcervo() {
        return registroAcervo;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    /** Preserva a origem do empréstimo para auditoria e políticas futuras. */
    public void vincularAReserva(Reserva reserva) {
        if (reserva == null || reserva.getBiblioteca() == null
                || reserva.getRegistroAcervo() == null
                || reserva.getObra() == null
                || reserva.getUsuario() == null
                || biblioteca == null || registroAcervo == null
                || obra == null || usuario == null) {
            throw new IllegalArgumentException(
                    "A reserva e o empréstimo precisam estar completamente vinculados.");
        }
        if (!mesmaEntidade(biblioteca, reserva.getBiblioteca())
                || !mesmaEntidade(registroAcervo, reserva.getRegistroAcervo())
                || !mesmaEntidade(obra, reserva.getObra())
                || !mesmaEntidade(usuario, reserva.getUsuario())) {
            throw new IllegalArgumentException(
                    "A reserva deve corresponder ao acervo e ao usuário do empréstimo.");
        }
        this.reservaOrigem = reserva;
    }

    private boolean mesmaEntidade(Usuario primeiro, Usuario segundo) {
        return primeiro == segundo || primeiro.getId() != null
                && primeiro.getId().equals(segundo.getId());
    }

    public LocalDate getDataEmprestimo() {
        return dataEmprestimo;
    }

    public Reserva getReservaOrigem() {
        return reservaOrigem;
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

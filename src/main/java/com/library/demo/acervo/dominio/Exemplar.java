package com.library.demo.acervo.dominio;

import java.util.Objects;

import com.library.demo.acervo.compatibilidade.StatusObra;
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
import jakarta.persistence.Table;

/** Unidade física de um registro no acervo de uma biblioteca. */
@Entity
@Table(name = "exemplares")
public class Exemplar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biblioteca_id", nullable = false)
    private Biblioteca biblioteca;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registro_acervo_id", nullable = false)
    private RegistroAcervo registroAcervo;

    @Column(nullable = false, length = 80)
    private String codigoTombo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusExemplar status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CondicaoExemplar condicao;

    @Column(length = 120)
    private String localizacao;

    @Column(length = 500)
    private String observacoes;

    protected Exemplar() {
        // Construtor exigido pelo JPA.
    }

    private Exemplar(
            RegistroAcervo registroAcervo,
            String codigoTombo,
            StatusExemplar status) {
        this.registroAcervo = Objects.requireNonNull(
                registroAcervo,
                "O registro de acervo é obrigatório.");
        this.biblioteca = Objects.requireNonNull(
                registroAcervo.getBiblioteca(),
                "A biblioteca do registro é obrigatória.");
        this.codigoTombo = exigirTexto(codigoTombo, "O código de tombo é obrigatório.");
        this.status = Objects.requireNonNull(status, "O status do exemplar é obrigatório.");
        this.condicao = CondicaoExemplar.BOM;
    }

    public static Exemplar inicialDe(
            RegistroAcervo registroAcervo,
            String codigoTombo,
            StatusObra statusObra) {
        return new Exemplar(
                registroAcervo,
                codigoTombo,
                StatusExemplar.aPartirDe(statusObra));
    }

    public static Exemplar novo(
            RegistroAcervo registroAcervo,
            String codigoTombo,
            CondicaoExemplar condicao,
            String localizacao,
            String observacoes) {
        Exemplar exemplar = new Exemplar(
                registroAcervo,
                codigoTombo,
                StatusExemplar.DISPONIVEL);
        exemplar.condicao = condicao == null ? CondicaoExemplar.BOM : condicao;
        exemplar.localizacao = limpar(localizacao, 120, "A localização");
        exemplar.observacoes = limpar(observacoes, 500, "As observações");
        return exemplar;
    }

    public void sincronizarStatusLegado(StatusObra statusObra) {
        status = StatusExemplar.aPartirDe(statusObra);
    }

    public void atualizarDadosFisicos(
            String codigoTombo,
            CondicaoExemplar condicao,
            String localizacao,
            String observacoes) {
        String novoTombo = exigirTexto(codigoTombo, "O código de tombo é obrigatório.");
        if (condicao == null) {
            throw new IllegalArgumentException("A condição do exemplar é obrigatória.");
        }
        String novaLocalizacao = limpar(localizacao, 120, "A localização");
        String novasObservacoes = limpar(observacoes, 500, "As observações");

        this.codigoTombo = novoTombo;
        this.condicao = condicao;
        this.localizacao = novaLocalizacao;
        this.observacoes = novasObservacoes;
    }

    public void reservar() {
        exigirStatus(StatusExemplar.DISPONIVEL,
                "Somente exemplares disponíveis podem ser reservados.");
        status = StatusExemplar.RESERVADO;
    }

    public void emprestar() {
        exigirStatus(StatusExemplar.DISPONIVEL,
                "Somente exemplares disponíveis podem ser emprestados.");
        status = StatusExemplar.EMPRESTADO;
    }

    /** Registra a retirada do exemplar que estava separado por uma reserva. */
    public void emprestarReserva() {
        exigirStatus(StatusExemplar.RESERVADO,
                "Somente exemplares reservados podem concluir uma retirada.");
        status = StatusExemplar.EMPRESTADO;
    }

    public void liberarReserva() {
        exigirStatus(StatusExemplar.RESERVADO,
                "Somente exemplares reservados podem ser liberados.");
        status = StatusExemplar.DISPONIVEL;
    }

    public void registrarDevolucao() {
        exigirStatus(StatusExemplar.EMPRESTADO,
                "Somente exemplares emprestados podem ser devolvidos.");
        status = StatusExemplar.DISPONIVEL;
    }

    private void exigirStatus(StatusExemplar esperado, String mensagem) {
        if (status != esperado) {
            throw new IllegalStateException(mensagem);
        }
    }

    private static String exigirTexto(String valor, String mensagem) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensagem);
        }
        return limpar(valor, 80, "O código de tombo");
    }

    private static String limpar(String valor, int limite, String campo) {
        String texto = valor == null || valor.isBlank() ? null : valor.trim();
        if (texto != null && texto.length() > limite) {
            throw new IllegalArgumentException(campo + " excede o limite de " + limite + " caracteres.");
        }
        return texto;
    }

    public Long getId() {
        return id;
    }

    public Biblioteca getBiblioteca() {
        return biblioteca;
    }

    public RegistroAcervo getRegistroAcervo() {
        return registroAcervo;
    }

    public String getCodigoTombo() {
        return codigoTombo;
    }

    public StatusExemplar getStatus() {
        return status;
    }

    public CondicaoExemplar getCondicao() {
        return condicao;
    }

    public String getLocalizacao() {
        return localizacao;
    }

    public String getObservacoes() {
        return observacoes;
    }
}

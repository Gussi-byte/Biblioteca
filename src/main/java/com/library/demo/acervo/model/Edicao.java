package com.library.demo.acervo.model;

import java.util.Locale;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Publicação específica e compartilhável de uma obra bibliográfica. */
@Entity
@Table(name = "edicoes")
public class Edicao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "obra_bibliografica_id", nullable = false)
    private ObraBibliografica obraBibliografica;

    private Integer anoPublicacao;

    private String editora;

    private String isbn;

    @Column(length = 32)
    private String isbnNormalizado;

    private String edicao;

    /** Campo transitório até a modelagem dos volumes reais do acervo. */
    private String volumeLegado;

    private String idioma;

    private Integer quantidadePaginas;

    private String nomeArquivoCapa;

    protected Edicao() {
        // Construtor exigido pelo JPA.
    }

    private Edicao(ObraBibliografica obraBibliografica, Obra obraLegada) {
        this.obraBibliografica = Objects.requireNonNull(
                obraBibliografica,
                "A obra bibliográfica é obrigatória.");
        sincronizarMetadados(obraLegada);
    }

    public static Edicao aPartirDe(
            ObraBibliografica obraBibliografica,
            Obra obraLegada) {
        return aPartirDe(obraBibliografica, obraLegada, null);
    }

    public static Edicao aPartirDe(
            ObraBibliografica obraBibliografica,
            Obra obraLegada,
            String editora) {
        Edicao edicao = new Edicao(obraBibliografica, obraLegada);
        edicao.editora = edicao.limpar(editora);
        return edicao;
    }

    public static Edicao nova(
            ObraBibliografica obraBibliografica,
            Integer anoPublicacao,
            String editora,
            String isbn,
            String numeroEdicao,
            String volume,
            String idioma,
            Integer quantidadePaginas) {
        Edicao edicao = new Edicao();
        edicao.obraBibliografica = Objects.requireNonNull(
                obraBibliografica,
                "A obra bibliográfica é obrigatória.");
        edicao.anoPublicacao = anoPublicacao;
        edicao.editora = edicao.limpar(editora);
        edicao.definirIsbn(isbn);
        edicao.edicao = edicao.limpar(numeroEdicao);
        edicao.volumeLegado = edicao.limpar(volume);
        edicao.idioma = edicao.limpar(idioma);
        edicao.quantidadePaginas = quantidadePaginas;
        return edicao;
    }

    /** Mantém a edição de compatibilidade alinhada ao formulário atual. */
    public void sincronizarMetadados(Obra obraLegada) {
        Objects.requireNonNull(obraLegada, "A obra legada é obrigatória.");
        anoPublicacao = obraLegada.getAnoPublicacao();
        definirIsbn(obraLegada.getIsbn());
        edicao = limpar(obraLegada.getEdicao());
        volumeLegado = limpar(obraLegada.getVolume());
        idioma = limpar(obraLegada.getIdioma());
        quantidadePaginas = obraLegada.getQuantidadePaginas();
        nomeArquivoCapa = limpar(obraLegada.getNomeArquivoCapa());
    }

    private void definirIsbn(String valor) {
        isbn = limpar(valor);
        if (isbn == null) {
            isbnNormalizado = null;
            return;
        }

        String normalizado = isbn
                .replaceAll("[^0-9Xx]", "")
                .toUpperCase(Locale.ROOT);
        isbnNormalizado = normalizado.isBlank() ? null : normalizado;
    }

    private String limpar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    public Long getId() {
        return id;
    }

    public ObraBibliografica getObraBibliografica() {
        return obraBibliografica;
    }

    public Integer getAnoPublicacao() {
        return anoPublicacao;
    }

    public String getEditora() {
        return editora;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getIsbnNormalizado() {
        return isbnNormalizado;
    }

    public String getEdicao() {
        return edicao;
    }

    public String getVolumeLegado() {
        return volumeLegado;
    }

    public String getIdioma() {
        return idioma;
    }

    public Integer getQuantidadePaginas() {
        return quantidadePaginas;
    }

    public String getNomeArquivoCapa() {
        return nomeArquivoCapa;
    }
}

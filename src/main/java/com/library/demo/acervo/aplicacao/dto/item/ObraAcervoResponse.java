package com.library.demo.acervo.aplicacao.dto.item;

import java.util.List;

/**
 * Representação de leitura de uma obra enviada pela API do acervo.
 * Autores e categorias são reduzidos a nomes para não expor o grafo JPA.
 */
public class ObraAcervoResponse {

    private Long id;

    private String titulo;

    private String subtitulo;

    private String descricao;

    private String status;

    private String tipo;

    private Integer anoPublicacao;

    private String isbn;

    private String edicao;

    private String volume;

    private String idioma;

    private Integer quantidadePaginas;

    private String nomeArquivoCapa;

    private String codigoCdu;

    private String editora;

    private DisponibilidadeObraResponse disponibilidade;

    private List<String> autores;

    private List<String> categorias;

    public ObraAcervoResponse() {
    }

    public ObraAcervoResponse(
            Long id,
            String titulo,
            String subtitulo,
            String descricao,
            String status,
            String tipo,
            Integer anoPublicacao,
            String isbn,
            String edicao,
            String volume,
            String idioma,
            Integer quantidadePaginas,
            String nomeArquivoCapa,
            String codigoCdu,
            String editora,
            DisponibilidadeObraResponse disponibilidade,
            List<String> autores,
            List<String> categorias
    ) {
        this.id = id;
        this.titulo = titulo;
        this.subtitulo = subtitulo;
        this.descricao = descricao;
        this.status = status;
        this.tipo = tipo;
        this.anoPublicacao = anoPublicacao;
        this.isbn = isbn;
        this.edicao = edicao;
        this.volume = volume;
        this.idioma = idioma;
        this.quantidadePaginas = quantidadePaginas;
        this.nomeArquivoCapa = nomeArquivoCapa;
        this.codigoCdu = codigoCdu;
        this.editora = editora;
        this.disponibilidade = disponibilidade;
        this.autores = autores;
        this.categorias = categorias;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getSubtitulo() {
        return subtitulo;
    }

    public void setSubtitulo(String subtitulo) {
        this.subtitulo = subtitulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public Integer getAnoPublicacao() {
        return anoPublicacao;
    }

    public void setAnoPublicacao(Integer anoPublicacao) {
        this.anoPublicacao = anoPublicacao;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getEdicao() {
        return edicao;
    }

    public void setEdicao(String edicao) {
        this.edicao = edicao;
    }

    public String getVolume() {
        return volume;
    }

    public void setVolume(String volume) {
        this.volume = volume;
    }

    public String getIdioma() {
        return idioma;
    }

    public void setIdioma(String idioma) {
        this.idioma = idioma;
    }

    public Integer getQuantidadePaginas() {
        return quantidadePaginas;
    }

    public void setQuantidadePaginas(Integer quantidadePaginas) {
        this.quantidadePaginas = quantidadePaginas;
    }

    public String getNomeArquivoCapa() {
        return nomeArquivoCapa;
    }

    public void setNomeArquivoCapa(String nomeArquivoCapa) {
        this.nomeArquivoCapa = nomeArquivoCapa;
    }

    public String getCodigoCdu() {
        return codigoCdu;
    }

    public void setCodigoCdu(String codigoCdu) {
        this.codigoCdu = codigoCdu;
    }

    public String getEditora() {
        return editora;
    }

    public void setEditora(String editora) {
        this.editora = editora;
    }

    public DisponibilidadeObraResponse getDisponibilidade() {
        return disponibilidade;
    }

    public void setDisponibilidade(DisponibilidadeObraResponse disponibilidade) {
        this.disponibilidade = disponibilidade;
    }

    public List<String> getAutores() {
        return autores;
    }

    public void setAutores(List<String> autores) {
        this.autores = autores;
    }

    public List<String> getCategorias() {
        return categorias;
    }

    public void setCategorias(List<String> categorias) {
        this.categorias = categorias;
    }
}

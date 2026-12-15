package com.library.demo.acervo.compatibilidade;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.ColumnDefault;

import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.catalogo.dominio.Autor;
import com.library.demo.catalogo.dominio.Categoria;
import com.library.demo.catalogo.dominio.TipoObra;

/**
 * Entidade central do acervo. Reúne os metadados bibliográficos, a capa e os
 * relacionamentos com autores e categorias; seu status controla se pode ser
 * reservada ou emprestada.
 */
@Entity
@Table(name = "obras")
public class Obra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biblioteca_id", nullable = false)
    private Biblioteca biblioteca;

    @Column(nullable = false)
    private String titulo;

    private String subtitulo;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusObra status = StatusObra.DISPONIVEL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @ColumnDefault("'LIVRO'")
    private TipoObra tipo = TipoObra.LIVRO;

    private Integer anoPublicacao;

    private String isbn;

    private String edicao;

    private String volume;

    private String idioma;

    private Integer quantidadePaginas;

    private String nomeArquivoCapa;

    @Column(length = 64)
    private String codigoCdu;

    @ManyToMany(fetch = FetchType.LAZY)
    @BatchSize(size = 50)
    @JoinTable(name = "obra_autor", joinColumns = @JoinColumn(name = "obra_id"), inverseJoinColumns = @JoinColumn(name = "autor_id"))
    private List<Autor> autores = new ArrayList<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @BatchSize(size = 50)
    @JoinTable(name = "obra_categoria", joinColumns = @JoinColumn(name = "obra_id"), inverseJoinColumns = @JoinColumn(name = "categoria_id"))
    private List<Categoria> categorias = new ArrayList<>();

    public Obra() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Biblioteca getBiblioteca() {
        return biblioteca;
    }

    public void associarBiblioteca(Biblioteca biblioteca) {
        if (biblioteca == null) {
            throw new IllegalArgumentException("A biblioteca da obra é obrigatória.");
        }
        this.biblioteca = biblioteca;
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

    public StatusObra getStatus() {
        return status;
    }

    public void setStatus(StatusObra status) {
        this.status = status;
    }

    public TipoObra getTipo() {
        return tipo;
    }

    public void setTipo(TipoObra tipo) {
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
        this.codigoCdu = codigoCdu == null || codigoCdu.isBlank()
                ? null
                : codigoCdu.trim();
    }

    public List<Autor> getAutores() {
        return autores;
    }

    public void setAutores(List<Autor> autores) {
        this.autores = autores;
    }

    public List<Categoria> getCategorias() {
        return categorias;
    }

    public void setCategorias(List<Categoria> categorias) {
        this.categorias = categorias;
    }

    @PrePersist
    public void prePersist() {
        if (status == null) {
            status = StatusObra.DISPONIVEL;
        }

        if (tipo == null) {
            tipo = TipoObra.LIVRO;
        }
    }
}

package com.library.demo.acervo.model;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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
import jakarta.persistence.Table;

/** Identidade bibliográfica compartilhável entre bibliotecas. */
@Entity
@Table(name = "obras_bibliograficas")
public class ObraBibliografica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titulo;

    private String subtitulo;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoObra tipo;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "obra_bibliografica_autor",
            joinColumns = @JoinColumn(name = "obra_bibliografica_id"),
            inverseJoinColumns = @JoinColumn(name = "autor_id"))
    private Set<Autor> autores = new LinkedHashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "obra_bibliografica_categoria",
            joinColumns = @JoinColumn(name = "obra_bibliografica_id"),
            inverseJoinColumns = @JoinColumn(name = "categoria_id"))
    private Set<Categoria> categorias = new LinkedHashSet<>();

    protected ObraBibliografica() {
        // Construtor exigido pelo JPA.
    }

    private ObraBibliografica(Obra obra) {
        sincronizarCom(obra);
    }

    public static ObraBibliografica aPartirDe(Obra obra) {
        return new ObraBibliografica(obra);
    }

    public static ObraBibliografica nova(
            String titulo,
            String subtitulo,
            String descricao,
            TipoObra tipo,
            List<Autor> autores,
            List<Categoria> categorias) {
        ObraBibliografica obra = new ObraBibliografica();
        obra.definirDados(
                titulo,
                subtitulo,
                descricao,
                tipo,
                autores,
                categorias);
        return obra;
    }

    public void sincronizarCom(Obra obra) {
        if (obra == null) {
            throw new IllegalArgumentException("A obra legada é obrigatória.");
        }
        definirDados(
                obra.getTitulo(),
                obra.getSubtitulo(),
                obra.getDescricao(),
                obra.getTipo(),
                obra.getAutores(),
                obra.getCategorias());
    }

    private void definirDados(
            String titulo,
            String subtitulo,
            String descricao,
            TipoObra tipo,
            List<Autor> autores,
            List<Categoria> categorias) {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("O título da obra é obrigatório.");
        }

        this.titulo = titulo.trim();
        this.subtitulo = limpar(subtitulo);
        this.descricao = limpar(descricao);
        this.tipo = tipo == null ? TipoObra.LIVRO : tipo;
        this.autores = autores == null
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(autores);
        this.categorias = categorias == null
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(categorias);
    }

    private String limpar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getSubtitulo() {
        return subtitulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public TipoObra getTipo() {
        return tipo;
    }

    public Set<Autor> getAutores() {
        return autores;
    }

    public Set<Categoria> getCategorias() {
        return categorias;
    }
}

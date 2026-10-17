package com.library.demo.acervo.model;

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
    private List<Autor> autores = new ArrayList<>();

    protected ObraBibliografica() {
        // Construtor exigido pelo JPA.
    }

    private ObraBibliografica(Obra obra) {
        sincronizarCom(obra);
    }

    public static ObraBibliografica aPartirDe(Obra obra) {
        return new ObraBibliografica(obra);
    }

    public void sincronizarCom(Obra obra) {
        if (obra == null || obra.getTitulo() == null || obra.getTitulo().isBlank()) {
            throw new IllegalArgumentException("O título da obra é obrigatório.");
        }

        titulo = obra.getTitulo().trim();
        subtitulo = limpar(obra.getSubtitulo());
        descricao = limpar(obra.getDescricao());
        tipo = obra.getTipo() == null ? TipoObra.LIVRO : obra.getTipo();
        autores = obra.getAutores() == null
                ? new ArrayList<>()
                : new ArrayList<>(obra.getAutores());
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

    public List<Autor> getAutores() {
        return autores;
    }
}

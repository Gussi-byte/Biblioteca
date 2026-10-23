package com.library.demo.catalogo.aplicacao;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.catalogo.dominio.Autor;
import com.library.demo.catalogo.dominio.Categoria;
import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.catalogo.persistencia.AutorRepository;
import com.library.demo.catalogo.persistencia.CategoriaRepository;
import com.library.demo.catalogo.persistencia.ObraBibliograficaRepository;
import com.library.demo.catalogo.aplicacao.dto.obra.ObraCriacaoRequest;
import com.library.demo.catalogo.aplicacao.dto.obra.ObraResumoResponse;

/** Cadastra identidades bibliograficas no catalogo compartilhado. */
@Service
public class CadastroCatalogoService {

    private final ObraBibliograficaRepository obras;
    private final AutorRepository autores;
    private final CategoriaRepository categorias;

    public CadastroCatalogoService(
            ObraBibliograficaRepository obras,
            AutorRepository autores,
            CategoriaRepository categorias) {
        this.obras = obras;
        this.autores = autores;
        this.categorias = categorias;
    }

    /** Cria uma obra sem tentar agrupa-la automaticamente por titulo. */
    @Transactional
    public ObraResumoResponse cadastrar(ObraCriacaoRequest dados) {
        if (dados == null) {
            throw new IllegalArgumentException(
                    "Os dados da obra bibliográfica são obrigatórios.");
        }

        ObraBibliografica obra = ObraBibliografica.nova(
                dados.titulo(),
                dados.subtitulo(),
                dados.descricao(),
                dados.tipo(),
                resolverAutores(dados.autores()),
                resolverCategorias(dados.categorias()));

        return CatalogoResponseMapper.paraResumo(obras.save(obra));
    }

    private List<Autor> resolverAutores(List<String> nomes) {
        return normalizarNomes(nomes).stream()
                .map(nome -> autores.findByNomeIgnoreCase(nome)
                        .orElseGet(() -> autores.save(new Autor(nome))))
                .toList();
    }

    private List<Categoria> resolverCategorias(List<String> nomes) {
        return normalizarNomes(nomes).stream()
                .map(nome -> categorias.findByNomeIgnoreCase(nome)
                        .orElseGet(() -> {
                            Categoria categoria = new Categoria();
                            categoria.setNome(nome);
                            return categorias.save(categoria);
                        }))
                .toList();
    }

    private List<String> normalizarNomes(List<String> nomes) {
        if (nomes == null || nomes.isEmpty()) {
            return List.of();
        }

        Map<String, String> nomesUnicos = new LinkedHashMap<>();
        for (String nome : nomes) {
            String nomeLimpo = limpar(nome);
            if (nomeLimpo == null) {
                throw new IllegalArgumentException(
                        "Autores e categorias não podem possuir nomes vazios.");
            }
            nomesUnicos.putIfAbsent(
                    nomeLimpo.toLowerCase(Locale.ROOT),
                    nomeLimpo);
        }
        return List.copyOf(nomesUnicos.values());
    }

    private String limpar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}

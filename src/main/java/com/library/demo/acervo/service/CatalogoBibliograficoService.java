package com.library.demo.acervo.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.dto.EdicaoCatalogoResumoDTO;
import com.library.demo.acervo.dto.NovaObraBibliograficaDTO;
import com.library.demo.acervo.dto.ObraBibliograficaResumoDTO;
import com.library.demo.acervo.dto.PaginaDTO;
import com.library.demo.acervo.model.Autor;
import com.library.demo.acervo.model.Categoria;
import com.library.demo.acervo.model.Edicao;
import com.library.demo.acervo.model.ObraBibliografica;
import com.library.demo.acervo.repository.AutorRepository;
import com.library.demo.acervo.repository.CategoriaRepository;
import com.library.demo.acervo.repository.EdicaoRepository;
import com.library.demo.acervo.repository.ObraBibliograficaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/** Mantém o catálogo compartilhado separado dos acervos institucionais. */
@Service
public class CatalogoBibliograficoService {

    private static final int TAMANHO_PADRAO = 20;
    private static final int TAMANHO_MAXIMO = 50;

    private final ObraBibliograficaRepository obras;
    private final EdicaoRepository edicoes;
    private final AutorRepository autores;
    private final CategoriaRepository categorias;

    public CatalogoBibliograficoService(
            ObraBibliograficaRepository obras,
            EdicaoRepository edicoes,
            AutorRepository autores,
            CategoriaRepository categorias) {
        this.obras = obras;
        this.edicoes = edicoes;
        this.autores = autores;
        this.categorias = categorias;
    }

    /** Cria uma obra sem tentar agrupá-la automaticamente por título. */
    @Transactional
    public ObraBibliograficaResumoDTO cadastrar(NovaObraBibliograficaDTO dados) {
        if (dados == null) {
            throw new IllegalArgumentException("Os dados da obra bibliográfica são obrigatórios.");
        }

        ObraBibliografica obra = ObraBibliografica.nova(
                dados.titulo(),
                dados.subtitulo(),
                dados.descricao(),
                dados.tipo(),
                resolverAutores(dados.autores()),
                resolverCategorias(dados.categorias()));

        return paraResumo(obras.save(obra));
    }

    @Transactional(readOnly = true)
    public PaginaDTO<ObraBibliograficaResumoDTO> pesquisar(
            String termo,
            Integer pagina,
            Integer tamanho) {
        int paginaValidada = pagina == null ? 0 : pagina;
        int tamanhoValidado = tamanho == null ? TAMANHO_PADRAO : tamanho;
        if (paginaValidada < 0) {
            throw new IllegalArgumentException("A página não pode ser negativa.");
        }
        if (tamanhoValidado <= 0 || tamanhoValidado > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException(
                    "O tamanho da página deve ficar entre 1 e " + TAMANHO_MAXIMO + ".");
        }

        Page<ObraBibliografica> resultado = obras.buscar(
                limpar(termo),
                PageRequest.of(paginaValidada, tamanhoValidado));
        List<ObraBibliograficaResumoDTO> itens = resultado.getContent()
                .stream()
                .map(this::paraResumo)
                .toList();

        return new PaginaDTO<>(
                itens,
                resultado.getNumber(),
                resultado.getSize(),
                resultado.getTotalElements(),
                resultado.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ObraBibliograficaResumoDTO detalhar(Long obraId) {
        return paraResumo(obterObra(obraId));
    }

    @Transactional(readOnly = true)
    public List<EdicaoCatalogoResumoDTO> listarEdicoes(Long obraId) {
        obterObra(obraId);
        return edicoes
                .findAllByObraBibliograficaIdOrderByAnoPublicacaoDescIdAsc(obraId)
                .stream()
                .map(this::paraResumo)
                .toList();
    }

    private ObraBibliografica obterObra(Long obraId) {
        if (obraId == null || obraId <= 0) {
            throw new IllegalArgumentException("A obra bibliográfica é obrigatória.");
        }
        return obras.findById(obraId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Obra bibliográfica não encontrada."));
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
            nomesUnicos.putIfAbsent(nomeLimpo.toLowerCase(Locale.ROOT), nomeLimpo);
        }
        return List.copyOf(nomesUnicos.values());
    }

    private ObraBibliograficaResumoDTO paraResumo(ObraBibliografica obra) {
        List<String> nomesAutores = obra.getAutores().stream()
                .map(autor -> Objects.requireNonNull(
                        autor,
                        "A obra bibliográfica não deve possuir autores nulos.")
                        .getNome())
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        List<String> nomesCategorias = obra.getCategorias().stream()
                .map(categoria -> Objects.requireNonNull(
                        categoria,
                        "A obra bibliográfica não deve possuir categorias nulas.")
                        .getNome())
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        return new ObraBibliograficaResumoDTO(
                obra.getId(),
                obra.getTitulo(),
                obra.getSubtitulo(),
                obra.getDescricao(),
                obra.getTipo(),
                nomesAutores,
                nomesCategorias);
    }

    private EdicaoCatalogoResumoDTO paraResumo(Edicao edicao) {
        return new EdicaoCatalogoResumoDTO(
                edicao.getId(),
                edicao.getObraBibliografica().getId(),
                edicao.getAnoPublicacao(),
                edicao.getEditora(),
                edicao.getIsbn(),
                edicao.getEdicao(),
                edicao.getVolumeLegado(),
                edicao.getIdioma(),
                edicao.getQuantidadePaginas(),
                edicao.getNomeArquivoCapa());
    }

    private String limpar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}

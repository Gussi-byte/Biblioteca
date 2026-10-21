package com.library.demo.catalogo.aplicacao;

import java.util.List;
import java.util.Objects;

import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.catalogo.aplicacao.dto.edicao.EdicaoResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.obra.ObraResumoResponse;

/** Converte o dominio do catalogo nos contratos expostos pela API. */
final class CatalogoResponseMapper {

    private CatalogoResponseMapper() {
    }

    static ObraResumoResponse paraResumo(ObraBibliografica obra) {
        List<String> nomesAutores = obra.getAutores().stream()
                .map(autor -> Objects.requireNonNull(
                        autor,
                        "A obra bibliografica nao deve possuir autores nulos.")
                        .getNome())
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        List<String> nomesCategorias = obra.getCategorias().stream()
                .map(categoria -> Objects.requireNonNull(
                        categoria,
                        "A obra bibliografica nao deve possuir categorias nulas.")
                        .getNome())
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        return new ObraResumoResponse(
                obra.getId(),
                obra.getTitulo(),
                obra.getSubtitulo(),
                obra.getDescricao(),
                obra.getTipo(),
                nomesAutores,
                nomesCategorias);
    }

    static EdicaoResumoResponse paraResumo(Edicao edicao) {
        return new EdicaoResumoResponse(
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
}

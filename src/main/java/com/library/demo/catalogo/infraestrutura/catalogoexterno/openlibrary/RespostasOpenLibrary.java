package com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import tools.jackson.databind.JsonNode;

/** Contratos de leitura do JSON externo, restritos ao adaptador Open Library. */
final class RespostasOpenLibrary {
    private RespostasOpenLibrary() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PesquisaResponse(
            @JsonAlias({"numFound", "num_found"}) long total,
            @JsonProperty("docs") List<DocumentoPesquisa> documentos) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record DocumentoPesquisa(
            @JsonProperty("key") String chave,
            @JsonProperty("title") String titulo,
            @JsonProperty("subtitle") String subtitulo,
            @JsonProperty("author_name") List<String> autores,
            @JsonProperty("first_publish_year") Integer primeiraPublicacao,
            @JsonProperty("edition_count") Integer quantidadeEdicoes,
            @JsonProperty("subject") List<String> assuntos,
            @JsonProperty("cover_i") Long capaId) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ObraResponse(
            @JsonProperty("title") String titulo,
            @JsonProperty("subtitle") String subtitulo,
            @JsonProperty("description") JsonNode descricao,
            @JsonProperty("first_publish_date") String primeiraPublicacao,
            @JsonProperty("subjects") List<String> assuntos,
            @JsonProperty("covers") List<Long> capas) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record EdicoesResponse(
            @JsonAlias({"size", "numFound", "num_found"}) long total,
            @JsonProperty("entries") List<DocumentoEdicao> edicoes) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record DocumentoEdicao(
            @JsonProperty("key") String chave,
            @JsonProperty("title") String titulo,
            @JsonProperty("subtitle") String subtitulo,
            @JsonProperty("publishers") List<String> editoras,
            @JsonProperty("isbn_13") List<String> isbn13,
            @JsonProperty("isbn_10") List<String> isbn10,
            @JsonProperty("edition_name") String nomeEdicao,
            @JsonProperty("publish_date") String dataPublicacao,
            @JsonProperty("languages") List<Referencia> idiomas,
            @JsonProperty("physical_format") String formatoFisico,
            @JsonProperty("pagination") String paginacao,
            @JsonProperty("series") List<String> series,
            @JsonProperty("number_of_pages") Integer quantidadePaginas,
            @JsonProperty("covers") List<Long> capas,
            @JsonProperty("works") List<Referencia> obras) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Referencia(@JsonProperty("key") String chave) {
    }
}

package com.library.demo.acervo.web.dto.edicao;

/** Identificadores produzidos ao cadastrar uma edição no acervo local. */
public record EdicaoCriadaResponse(
        Long obraBibliograficaId,
        Long edicaoId,
        Long registroAcervoId) {
}

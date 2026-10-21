package com.library.demo.acervo.aplicacao.dto.edicao;

/** Identificadores produzidos ao cadastrar uma edição no acervo local. */
public record EdicaoCriacaoResponse(
        Long obraBibliograficaId,
        Long edicaoId,
        Long registroAcervoId) {
}

package com.library.demo.acervo.dto;

/** Identificadores produzidos ao cadastrar uma edição no acervo local. */
public record EdicaoAcervoCriadaDTO(
        Long obraBibliograficaId,
        Long edicaoId,
        Long registroAcervoId) {
}

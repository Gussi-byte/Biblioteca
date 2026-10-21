package com.library.demo.acervo.aplicacao.dto.registro;

/** Identifica um novo vínculo institucional com uma edição compartilhada. */
public record RegistroCriacaoResponse(
        Long edicaoId,
        Long registroAcervoId) {
}

package com.library.demo.acervo.web.dto.registro;

/** Identifica um novo vínculo institucional com uma edição compartilhada. */
public record RegistroCriadoResponse(
        Long edicaoId,
        Long registroAcervoId) {
}

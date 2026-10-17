package com.library.demo.acervo.dto;

/** Identifica um novo vínculo institucional com uma edição compartilhada. */
public record RegistroAcervoCriadoDTO(
        Long edicaoId,
        Long registroAcervoId) {
}

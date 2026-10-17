package com.library.demo.acervo.dto;

import com.library.demo.acervo.model.SituacaoRegistroAcervo;

/** Confirma o estado de publicação de um registro institucional. */
public record SituacaoRegistroAcervoDTO(
        Long registroAcervoId,
        SituacaoRegistroAcervo situacao) {
}

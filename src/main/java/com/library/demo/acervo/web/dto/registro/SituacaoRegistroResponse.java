package com.library.demo.acervo.web.dto.registro;

import com.library.demo.acervo.dominio.SituacaoRegistroAcervo;

/** Confirma o estado de publicação de um registro institucional. */
public record SituacaoRegistroResponse(
        Long registroAcervoId,
        SituacaoRegistroAcervo situacao) {
}

package com.library.demo.acervo.aplicacao.dto.registro;

import com.library.demo.acervo.dominio.SituacaoRegistroAcervo;

/** Confirma o estado de publicação de um registro institucional. */
public record RegistroSituacaoResponse(
        Long registroAcervoId,
        SituacaoRegistroAcervo situacao) {
}

package com.library.demo.acervo.aplicacao.dto.registro;

import com.library.demo.acervo.dominio.SituacaoRegistroAcervo;

import jakarta.validation.constraints.NotNull;

/** Solicitação explícita de publicação ou retirada de um registro do catálogo. */
public record RegistroSituacaoAtualizacaoRequest(
        @NotNull(message = "A situação do registro é obrigatória.")
        SituacaoRegistroAcervo situacao) {
}

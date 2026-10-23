package com.library.demo.preferencia.aplicacao.dto;

import jakarta.validation.constraints.NotBlank;

/** Recebe o código do tema escolhido pelo administrador. */
public record TemaAtualizacaoRequest(
        @NotBlank(message = "Selecione um tema para a biblioteca.")
        String tema) {
}

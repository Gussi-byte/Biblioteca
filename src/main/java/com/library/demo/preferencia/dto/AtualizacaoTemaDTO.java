package com.library.demo.preferencia.dto;

import jakarta.validation.constraints.NotBlank;

/** Recebe o código do tema escolhido pelo administrador. */
public record AtualizacaoTemaDTO(
        @NotBlank(message = "Selecione um tema para a biblioteca.")
        String tema) {
}

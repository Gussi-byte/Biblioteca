package com.library.demo.acervo.aplicacao.dto.exemplar;

import com.library.demo.acervo.dominio.CondicaoExemplar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados físicos de uma nova cópia pertencente à biblioteca ativa. */
public record ExemplarCriacaoRequest(
        @NotBlank(message = "O código de tombo é obrigatório.")
        @Size(max = 80, message = "O código de tombo deve ter no máximo 80 caracteres.")
        String codigoTombo,

        CondicaoExemplar condicao,

        @Size(max = 120, message = "A localização deve ter no máximo 120 caracteres.")
        String localizacao,

        @Size(max = 500, message = "As observações devem ter no máximo 500 caracteres.")
        String observacoes) {
}

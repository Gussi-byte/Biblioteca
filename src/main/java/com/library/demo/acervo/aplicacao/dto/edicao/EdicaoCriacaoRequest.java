package com.library.demo.acervo.aplicacao.dto.edicao;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Dados mínimos para cadastrar uma edição no acervo da biblioteca ativa. */
public record EdicaoCriacaoRequest(
        @Min(value = 0, message = "O ano de publicação não pode ser negativo.")
        @Max(value = 9999, message = "O ano de publicação deve ter até quatro dígitos.")
        Integer anoPublicacao,

        @Size(max = 255, message = "A editora deve ter no máximo 255 caracteres.")
        String editora,

        @Size(max = 255, message = "O ISBN deve ter no máximo 255 caracteres.")
        String isbn,

        @Size(max = 255, message = "A edição deve ter no máximo 255 caracteres.")
        String numeroEdicao,

        @Size(max = 255, message = "O volume deve ter no máximo 255 caracteres.")
        String volume,

        @Size(max = 255, message = "O idioma deve ter no máximo 255 caracteres.")
        String idioma,

        @Positive(message = "A quantidade de páginas deve ser positiva.")
        Integer quantidadePaginas,

        @Size(max = 64, message = "O CDU deve ter no máximo 64 caracteres.")
        String codigoCdu) {
}

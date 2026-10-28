package com.library.demo.acervo.aplicacao.dto.registro;

import jakarta.validation.constraints.Size;

/** Dados locais usados ao vincular uma edição existente à biblioteca ativa. */
public record RegistroCriacaoRequest(
        @Size(max = 64, message = "O CDU deve ter no máximo 64 caracteres.")
        String codigoCdu) {
}

package com.library.demo.usuario.aplicacao.dto;

/** Resultado da pré-verificação de exclusão de uma conta institucional. */
public record UsuarioExclusaoResponse(
        boolean permitida,
        String motivo,
        boolean encerraPendencias) {
}

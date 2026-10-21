package com.library.demo.acervo.aplicacao;

/** Validacoes basicas compartilhadas pelos casos de uso do acervo. */
final class ValidacaoAcervo {

    private ValidacaoAcervo() {
    }

    static void validarId(Long id, String mensagem) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(mensagem);
        }
    }
}

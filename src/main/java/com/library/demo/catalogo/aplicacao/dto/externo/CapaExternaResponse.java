package com.library.demo.catalogo.aplicacao.dto.externo;

/** Imagem de capa validada pelo adaptador da fonte externa. */
public record CapaExternaResponse(
        String nomeArquivo,
        String tipoConteudo,
        byte[] conteudo) {

    public CapaExternaResponse {
        conteudo = conteudo == null ? new byte[0] : conteudo.clone();
    }

    @Override
    public byte[] conteudo() {
        return conteudo.clone();
    }
}

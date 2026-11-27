package com.library.demo.usuario.aplicacao.dto;

import java.util.List;

/** Página iniciada em zero; indicadores representam toda a biblioteca. */
public record UsuariosGestaoPaginaResponse(
        List<UsuarioGestaoResponse> itens,
        int pagina,
        int tamanho,
        long totalItens,
        int totalPaginas,
        Resumo resumo) {

    public record Resumo(long total, long ativos, long equipe, long suspensos) { }
}

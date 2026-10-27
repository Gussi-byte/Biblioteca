package com.library.demo.usuario.aplicacao.dto;

import java.util.List;

/** Histórico de circulação limitado e isolado pelo vínculo institucional. */
public record UsuarioHistoricoResponse(
        Long usuarioId,
        String nomeUsuario,
        long totalEmprestimos,
        long totalReservas,
        long totalAlteracoes,
        List<UsuarioHistoricoItemResponse> itens) {
}

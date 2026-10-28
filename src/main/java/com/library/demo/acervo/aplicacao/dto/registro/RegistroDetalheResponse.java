package com.library.demo.acervo.aplicacao.dto.registro;

import java.util.List;

import com.library.demo.acervo.dominio.SituacaoRegistroAcervo;
import com.library.demo.acervo.aplicacao.dto.exemplar.ExemplarResumoResponse;

/** Visão administrativa de uma edição presente na biblioteca ativa. */
public record RegistroDetalheResponse(
        Long registroAcervoId,
        Long obraBibliograficaId,
        String titulo,
        Long edicaoId,
        Integer anoPublicacao,
        String editora,
        String isbn,
        String numeroEdicao,
        String idioma,
        Integer quantidadePaginas,
        String codigoCdu,
        SituacaoRegistroAcervo situacao,
        List<ExemplarResumoResponse> exemplares) {
}

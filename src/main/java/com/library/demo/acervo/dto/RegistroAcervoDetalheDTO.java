package com.library.demo.acervo.dto;

import java.util.List;

import com.library.demo.acervo.model.SituacaoRegistroAcervo;

/** Visão administrativa de uma edição presente na biblioteca ativa. */
public record RegistroAcervoDetalheDTO(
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
        List<ExemplarResumoDTO> exemplares) {
}

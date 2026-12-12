package com.library.demo.acervo.aplicacao.dto;

import java.util.List;
import com.library.demo.acervo.aplicacao.dto.item.ObraAcervoResponse;

/** Página do acervo; o total considera todos os registros que atendem ao filtro. */
public record PaginaAcervoResponse(List<ObraAcervoResponse> itens, int pagina, int tamanho,
        long totalItens, int totalPaginas) { }

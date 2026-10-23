package com.library.demo.catalogo.aplicacao;

import com.library.demo.catalogo.aplicacao.dto.PaginaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.CapaExternaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaDetalheResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaResumoResponse;

/** Porta de consulta a fontes bibliograficas externas. */
public interface CatalogoExternoGateway {

    PaginaResponse<ObraExternaResumoResponse> pesquisarObras(
            String termo,
            int pagina,
            int tamanho);

    ObraExternaDetalheResponse detalharObra(String obraExternaId);

    PaginaResponse<EdicaoExternaResumoResponse> listarEdicoes(
            String obraExternaId,
            int pagina,
            int tamanho);

    EdicaoExternaResumoResponse detalharEdicao(
            String obraExternaId,
            String edicaoExternaId);

    CapaExternaResponse baixarCapa(String identificadorCapa);
}

package com.library.demo.catalogo.aplicacao;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.catalogo.persistencia.EdicaoRepository;
import com.library.demo.catalogo.persistencia.ObraBibliograficaRepository;
import com.library.demo.catalogo.aplicacao.dto.edicao.EdicaoResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.obra.ObraResumoResponse;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.catalogo.aplicacao.dto.PaginaResponse;

/** Consulta o catalogo compartilhado sem expor entidades de persistencia. */
@Service
public class ConsultaCatalogoService {

    private static final int TAMANHO_PADRAO = 20;
    private static final int TAMANHO_MAXIMO = 50;

    private final ObraBibliograficaRepository obras;
    private final EdicaoRepository edicoes;

    public ConsultaCatalogoService(
            ObraBibliograficaRepository obras,
            EdicaoRepository edicoes) {
        this.obras = obras;
        this.edicoes = edicoes;
    }

    @Transactional(readOnly = true)
    public PaginaResponse<ObraResumoResponse> pesquisar(
            String termo,
            Integer pagina,
            Integer tamanho) {
        int paginaValidada = pagina == null ? 0 : pagina;
        int tamanhoValidado = tamanho == null ? TAMANHO_PADRAO : tamanho;
        if (paginaValidada < 0) {
            throw new IllegalArgumentException("A página não pode ser negativa.");
        }
        if (tamanhoValidado <= 0 || tamanhoValidado > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException(
                    "O tamanho da pagina deve ficar entre 1 e "
                            + TAMANHO_MAXIMO + ".");
        }

        Page<ObraBibliografica> resultado = obras.buscar(
                limpar(termo),
                PageRequest.of(paginaValidada, tamanhoValidado));
        List<ObraResumoResponse> itens = resultado.getContent()
                .stream()
                .map(CatalogoResponseMapper::paraResumo)
                .toList();

        return new PaginaResponse<>(
                itens,
                resultado.getNumber(),
                resultado.getSize(),
                resultado.getTotalElements(),
                resultado.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ObraResumoResponse detalhar(Long obraId) {
        return CatalogoResponseMapper.paraResumo(obterObra(obraId));
    }

    @Transactional(readOnly = true)
    public List<EdicaoResumoResponse> listarEdicoes(Long obraId) {
        obterObra(obraId);
        return edicoes
                .findAllByObraBibliograficaIdOrderByAnoPublicacaoDescIdAsc(obraId)
                .stream()
                .map(CatalogoResponseMapper::paraResumo)
                .toList();
    }

    private ObraBibliografica obterObra(Long obraId) {
        if (obraId == null || obraId <= 0) {
            throw new IllegalArgumentException(
                    "A obra bibliográfica é obrigatória.");
        }
        return obras.findById(obraId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Obra bibliográfica não encontrada."));
    }

    private String limpar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}

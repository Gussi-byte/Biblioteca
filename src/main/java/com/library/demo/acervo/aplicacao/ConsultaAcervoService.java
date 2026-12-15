package com.library.demo.acervo.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.dominio.ConsultaCatalogo;
import com.library.demo.compartilhado.LimitesPaginacao;
import com.library.demo.acervo.aplicacao.dto.PaginaAcervoResponse;
import com.library.demo.acervo.aplicacao.dto.FiltrosAcervoResponse;
import com.library.demo.acervo.persistencia.ConsultaCatalogoRepository;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.dominio.StatusExemplar;
import com.library.demo.acervo.aplicacao.dto.item.DisponibilidadeObraResponse;
import com.library.demo.acervo.persistencia.ObraRepository;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.acervo.aplicacao.dto.item.ObraAcervoResponse;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/**
 * Serviço de consulta do catálogo. Carrega entidades e as converte para o DTO
 * enxuto consumido pelas páginas públicas.
 */
@Service
public class ConsultaAcervoService {

    private final ObraRepository obraRepository;
    private final ConsultaCatalogoRepository catalogo;
    private final RegistroAcervoRepository registroRepository;
    private final ExemplarRepository exemplarRepository;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public ConsultaAcervoService(
            ObraRepository obraRepository,
            RegistroAcervoRepository registroRepository,
            ExemplarRepository exemplarRepository,
            ServicoBibliotecaAtual bibliotecaAtual,
            ConsultaCatalogoRepository catalogo) {
        this.obraRepository = obraRepository;
        this.catalogo = catalogo;
        this.registroRepository = registroRepository;
        this.exemplarRepository = exemplarRepository;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    @Transactional(readOnly = true)
    public PaginaAcervoResponse listarObras(ConsultaCatalogo filtro) {
        var pagina = catalogo.consultar(bibliotecaAtual.obter().getId(), filtro);
        var itens = pagina.getContent().stream()
                .map(obra -> converterParaDTO(obra, DetalhesFisicos.vazios())).toList();
        return new PaginaAcervoResponse(itens, pagina.getNumber(), pagina.getSize(),
                pagina.getTotalElements(), Math.max(1, pagina.getTotalPages()));
    }

    @Transactional(readOnly = true)
    public FiltrosAcervoResponse filtros(int pagina, int tamanho) {
        LimitesPaginacao.validar(pagina, tamanho, 100);
        var dados = catalogo.filtros(bibliotecaAtual.obter().getId(), pagina, tamanho);
        var categorias = dados.categorias().stream()
                .map(c -> new FiltrosAcervoResponse.Categoria(c.nome(), c.quantidade())).toList();
        return new FiltrosAcervoResponse(dados.tipos(), dados.periodos(), categorias,
                dados.pagina(), dados.tamanho(), dados.totalCategorias(), dados.haMais());
    }

    /** Localiza uma obra ou produz o erro de domínio traduzido para HTTP 404. */
    @Transactional(readOnly = true)
    public ObraAcervoResponse buscarPorId(Long id) {

        Long bibliotecaId = bibliotecaAtual.obter().getId();
        Obra obra = obraRepository.findByIdAndBibliotecaId(
                id,
                bibliotecaId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado("Obra não encontrada com ID: " + id));

        return converterParaDTO(
                obra,
                buscarDetalhesFisicos(obra, bibliotecaId));
    }

    private DetalhesFisicos buscarDetalhesFisicos(Obra obra, Long bibliotecaId) {
        return registroRepository
                .findByObraLegadaIdAndBibliotecaId(obra.getId(), bibliotecaId)
                .map(registro -> {
                    List<Exemplar> exemplares = exemplarRepository
                            .findAllByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
                                    registro.getId(),
                                    bibliotecaId);

                    int disponiveis = (int) exemplares.stream()
                            .filter(exemplar -> exemplar.getStatus() == StatusExemplar.DISPONIVEL)
                            .count();

                    List<String> localizacoes = exemplares.stream()
                            .map(exemplar -> exemplar.getLocalizacao())
                            .filter(localizacao -> localizacao != null && !localizacao.isBlank())
                            .map(localizacao -> localizacao.trim())
                            .distinct()
                            .toList();

                    DisponibilidadeObraResponse disponibilidade = new DisponibilidadeObraResponse(
                            exemplares.size(),
                            disponiveis,
                            obra.getStatus() == StatusObra.DISPONIVEL && disponiveis > 0,
                            localizacoes);

                    return new DetalhesFisicos(
                            registro.getEdicao().getEditora(),
                            disponibilidade);
                })
                .orElseGet(DetalhesFisicos::semRegistro);
    }

    private ObraAcervoResponse converterParaDTO(
            Obra obra,
            DetalhesFisicos detalhesFisicos) {

        List<String> autores = obra.getAutores()
                .stream()
                .map(autor -> autor.getNome())
                .toList();

        List<String> categorias = obra.getCategorias()
                .stream()
                .map(categoria -> categoria.getNome())
                .toList();

        return new ObraAcervoResponse(
                obra.getId(),
                obra.getTitulo(),
                obra.getSubtitulo(),
                obra.getDescricao(),
                obra.getStatus() != null
                        ? obra.getStatus().toString()
                        : null,
                obra.getTipo() != null
                        ? obra.getTipo().toString()
                        : null,
                obra.getAnoPublicacao(),
                obra.getIsbn(),
                obra.getEdicao(),
                obra.getVolume(),
                obra.getIdioma(),
                obra.getQuantidadePaginas(),
                obra.getNomeArquivoCapa(),
                obra.getCodigoCdu(),
                detalhesFisicos.editora(),
                detalhesFisicos.disponibilidade(),
                autores,
                categorias);
    }

    private record DetalhesFisicos(
            String editora,
            DisponibilidadeObraResponse disponibilidade) {

        private static DetalhesFisicos vazios() {
            return new DetalhesFisicos(null, null);
        }

        private static DetalhesFisicos semRegistro() {
            return new DetalhesFisicos(
                    null,
                    new DisponibilidadeObraResponse(0, 0, false, List.of()));
        }
    }
}

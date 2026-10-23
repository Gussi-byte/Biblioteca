package com.library.demo.acervo.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final RegistroAcervoRepository registroRepository;
    private final ExemplarRepository exemplarRepository;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public ConsultaAcervoService(
            ObraRepository obraRepository,
            RegistroAcervoRepository registroRepository,
            ExemplarRepository exemplarRepository,
            ServicoBibliotecaAtual bibliotecaAtual) {
        this.obraRepository = obraRepository;
        this.registroRepository = registroRepository;
        this.exemplarRepository = exemplarRepository;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    /** Lista o catálogo completo já desacoplado das entidades JPA. */
    @Transactional(readOnly = true)
    public List<ObraAcervoResponse> listarObras() {

        List<Obra> obras = obraRepository.findAllByBibliotecaId(
                bibliotecaAtual.obter().getId());

        return obras.stream()
                .map(obra -> converterParaDTO(obra, DetalhesFisicos.vazios()))
                .toList();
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

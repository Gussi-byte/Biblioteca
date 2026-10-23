package com.library.demo.acervo.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.persistencia.ObraRepository;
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
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public ConsultaAcervoService(
            ObraRepository obraRepository,
            RegistroAcervoRepository registroRepository,
            ServicoBibliotecaAtual bibliotecaAtual) {
        this.obraRepository = obraRepository;
        this.registroRepository = registroRepository;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    /** Lista o catálogo completo já desacoplado das entidades JPA. */
    @Transactional(readOnly = true)
    public List<ObraAcervoResponse> listarObras() {

        List<Obra> obras = obraRepository.findAllByBibliotecaId(
                bibliotecaAtual.obter().getId());

        return obras.stream()
                .map(obra -> converterParaDTO(obra, null))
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
                buscarEditora(obra.getId(), bibliotecaId));
    }

    private String buscarEditora(Long obraId, Long bibliotecaId) {
        return registroRepository
                .findByObraLegadaIdAndBibliotecaId(obraId, bibliotecaId)
                .map(registro -> registro.getEdicao().getEditora())
                .orElse(null);
    }

    private ObraAcervoResponse converterParaDTO(
            Obra obra,
            String editora) {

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
                editora,
                autores,
                categorias);
    }
}

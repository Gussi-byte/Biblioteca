package com.library.demo.acervo.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.dto.ObraAcervoDTO;
import com.library.demo.acervo.model.Obra;
import com.library.demo.acervo.repository.ObraRepository;
import com.library.demo.biblioteca.servico.ServicoBibliotecaAtual;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/**
 * Serviço de consulta do catálogo. Carrega entidades e as converte para o DTO
 * enxuto consumido pelas páginas públicas.
 */
@Service
public class AcervoService {

    private final ObraRepository obraRepository;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public AcervoService(
            ObraRepository obraRepository,
            ServicoBibliotecaAtual bibliotecaAtual) {
        this.obraRepository = obraRepository;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    /** Lista o catálogo completo já desacoplado das entidades JPA. */
    @Transactional(readOnly = true)
    public List<ObraAcervoDTO> listarObras() {

        List<Obra> obras = obraRepository.findAllByBibliotecaId(
                bibliotecaAtual.obter().getId());

        return obras.stream()
                .map(this::converterParaDTO)
                .toList();
    }

    /** Localiza uma obra ou produz o erro de domínio traduzido para HTTP 404. */
    @Transactional(readOnly = true)
    public ObraAcervoDTO buscarPorId(Long id) {

        Obra obra = obraRepository.findByIdAndBibliotecaId(
                id,
                bibliotecaAtual.obter().getId())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado("Obra não encontrada com ID: " + id));

        return converterParaDTO(obra);
    }

    private ObraAcervoDTO converterParaDTO(Obra obra) {

        List<String> autores = obra.getAutores()
                .stream()
                .map(autor -> autor.getNome())
                .toList();

        List<String> categorias = obra.getCategorias()
                .stream()
                .map(categoria -> categoria.getNome())
                .toList();

        return new ObraAcervoDTO(
                obra.getId(),
                obra.getTitulo(),
                obra.getSubtitulo(),
                obra.getDescricao(),
                obra.getStatus() != null
                        ? obra.getStatus().toString()
                        : null,
                obra.getAnoPublicacao(),
                obra.getIsbn(),
                obra.getEdicao(),
                obra.getVolume(),
                obra.getIdioma(),
                obra.getQuantidadePaginas(),
                obra.getNomeArquivoCapa(),
                obra.getCodigoCdu(),
                autores,
                categorias);
    }
}

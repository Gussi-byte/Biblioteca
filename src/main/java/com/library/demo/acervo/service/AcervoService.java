package com.library.demo.acervo.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.dto.ObraAcervoDTO;
import com.library.demo.acervo.model.Obra;
import com.library.demo.acervo.repository.ObraRepository;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/**
 * Serviço de consulta do catálogo. Carrega entidades e as converte para o DTO
 * enxuto consumido pelas páginas públicas.
 */
@Service
public class AcervoService {

    private final ObraRepository obraRepository;

    public AcervoService(ObraRepository obraRepository) {
        this.obraRepository = obraRepository;
    }

    /** Lista o catálogo completo já desacoplado das entidades JPA. */
    @Transactional(readOnly = true)
    public List<ObraAcervoDTO> listarObras() {

        List<Obra> obras = obraRepository.findAll();

        return obras.stream()
                .map(this::converterParaDTO)
                .toList();
    }

    /** Localiza uma obra ou produz o erro de domínio traduzido para HTTP 404. */
    @Transactional(readOnly = true)
    public ObraAcervoDTO buscarPorId(Long id) {

        Obra obra = obraRepository.findById(id)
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
                autores,
                categorias);
    }
}

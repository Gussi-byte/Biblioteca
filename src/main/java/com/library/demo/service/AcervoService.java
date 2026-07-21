package com.library.demo.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.dto.ObraAcervoDTO;
import com.library.demo.model.Obra;
import com.library.demo.repository.ObraRepository;

@Service
public class AcervoService {

    private final ObraRepository obraRepository;

    public AcervoService(ObraRepository obraRepository) {
        this.obraRepository = obraRepository;
    }

    @Transactional(readOnly = true)
    public List<ObraAcervoDTO> listarObras() {

        List<Obra> obras = obraRepository.findAll();

        return obras.stream()
                .map(this::converterParaDTO)
                .toList();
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
                categorias
        );
    }
}

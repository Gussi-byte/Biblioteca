package com.library.demo.biblioteca.aplicacao;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.library.demo.acervo.dominio.SituacaoRegistroAcervo;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.biblioteca.aplicacao.dto.BibliotecaPortalResponse;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;
import com.library.demo.biblioteca.persistencia.BibliotecaRepository;

/** Consulta somente instituições que podem ser descobertas sem autenticação. */
@Service
public class PortalBibliotecasService {

    private final BibliotecaRepository bibliotecas;
    private final RegistroAcervoRepository registrosAcervo;

    public PortalBibliotecasService(
            BibliotecaRepository bibliotecas,
            RegistroAcervoRepository registrosAcervo) {
        this.bibliotecas = bibliotecas;
        this.registrosAcervo = registrosAcervo;
    }

    @Transactional(readOnly = true)
    public List<BibliotecaPortalResponse> listarPublicas() {
        return bibliotecas
                .findAllByAtivaTrueAndVisibilidadeOrderByNomeAsc(
                        VisibilidadeBiblioteca.PUBLICA)
                .stream()
                .map(this::converter)
                .toList();
    }

    @Transactional(readOnly = true)
    public BibliotecaPortalResponse obterPublicaAtiva(String slug) {
        return localizarPublicaAtiva(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public Optional<BibliotecaPortalResponse> localizarPublicaAtiva(String slug) {
        return bibliotecas.findBySlugAndAtivaTrueAndVisibilidade(
                        slug,
                        VisibilidadeBiblioteca.PUBLICA)
                .map(this::converter);
    }

    private BibliotecaPortalResponse converter(Biblioteca biblioteca) {
        long quantidadeObras = registrosAcervo.countByBibliotecaIdAndSituacao(
                biblioteca.getId(),
                SituacaoRegistroAcervo.ATIVO);
        return BibliotecaPortalResponse.de(biblioteca, quantidadeObras);
    }
}

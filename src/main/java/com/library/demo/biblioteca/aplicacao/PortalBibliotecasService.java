package com.library.demo.biblioteca.aplicacao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

/** Consulta a galeria pública e as instituições privadas autorizadas à conta. */
@Service
public class PortalBibliotecasService {

    private final BibliotecaRepository bibliotecas;
    private final RegistroAcervoRepository registrosAcervo;
    private final com.library.demo.biblioteca.persistencia.ImagemBibliotecaRepository imagens;
    private final AcessoBibliotecaPrivada acesso;

    public PortalBibliotecasService(
            BibliotecaRepository bibliotecas,
            RegistroAcervoRepository registrosAcervo,
            com.library.demo.biblioteca.persistencia.ImagemBibliotecaRepository imagens, AcessoBibliotecaPrivada acesso) {
        this.bibliotecas = bibliotecas;
        this.registrosAcervo = registrosAcervo;
        this.imagens = imagens;
        this.acesso = acesso;
    }

    @Transactional(readOnly = true)
    public List<BibliotecaPortalResponse> listarPublicas() {
        List<Biblioteca> publicas = bibliotecas
                .findAllByAtivaTrueAndVisibilidadeOrderByNomeAsc(
                        VisibilidadeBiblioteca.PUBLICA);
        return converterLista(publicas);
    }

    @Transactional(readOnly = true)
    public List<BibliotecaPortalResponse> listarPrivadas(org.springframework.security.core.Authentication autenticacao) {
        return acesso.contaAtiva(autenticacao).map(id -> converterLista(bibliotecas.privadasAutorizadas(
                id, VisibilidadeBiblioteca.PRIVADA))).orElseGet(List::of);
    }

    @Transactional(readOnly = true)
    public BibliotecaPortalResponse obterParaAcesso(String slug, org.springframework.security.core.Authentication autenticacao) {
        return bibliotecas.findBySlugAndAtivaTrue(slug).filter(b -> acesso.permitido(b, autenticacao))
                .map(this::converter).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private List<BibliotecaPortalResponse> converterLista(List<Biblioteca> publicas) {
        if (publicas.isEmpty()) return List.of();

        List<Long> ids = publicas.stream().map(biblioteca -> biblioteca.getId()).toList();
        var comImagem = new java.util.HashSet<>(imagens.bibliotecasComImagem(ids));
        Map<Long, Long> totais = new HashMap<>();
        for (var contagem : registrosAcervo.contarPorBibliotecasESituacao(ids, SituacaoRegistroAcervo.ATIVO)) {
            totais.put(contagem.getBibliotecaId(), contagem.getQuantidade());
        }
        return publicas.stream()
                .map(biblioteca -> BibliotecaPortalResponse.de(
                        biblioteca, totais.getOrDefault(biblioteca.getId(), 0L), comImagem.contains(biblioteca.getId())))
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
        return BibliotecaPortalResponse.de(biblioteca, quantidadeObras, imagens.existsByBibliotecaId(biblioteca.getId()));
    }
}

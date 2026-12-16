package com.library.demo.biblioteca.web.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.util.UriComponentsBuilder;

import com.library.demo.biblioteca.aplicacao.PortalBibliotecasService;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.biblioteca.aplicacao.dto.BibliotecaPortalResponse;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

import jakarta.servlet.http.HttpSession;

/** Porta pública e neutra para descoberta e acesso às bibliotecas. */
@Controller
public class PortalBibliotecasController {

    private final PortalBibliotecasService portal;
    private final ContextoBibliotecaSessao contextoBiblioteca;
    private final FachadaUsuarioAutenticado usuarioAutenticado;
    private final ServicoVinculoBiblioteca vinculos;

    public PortalBibliotecasController(
            PortalBibliotecasService portal,
            ContextoBibliotecaSessao contextoBiblioteca,
            FachadaUsuarioAutenticado usuarioAutenticado,
            ServicoVinculoBiblioteca vinculos) {
        this.portal = portal;
        this.contextoBiblioteca = contextoBiblioteca;
        this.usuarioAutenticado = usuarioAutenticado;
        this.vinculos = vinculos;
    }

    @GetMapping({"/", "/portal"})
    public String exibirPortal(Model modelo) {
        var ultimaBiblioteca = contextoBiblioteca.slugSelecionado()
                .flatMap(portal::localizarPublicaAtiva)
                .orElse(null);
        modelo.addAttribute("ultimaBiblioteca", ultimaBiblioteca);
        return "portal/inicio";
    }

    @GetMapping("/portal/bibliotecas")
    public String exibirGaleria(Model modelo, CsrfToken csrfToken, Authentication autenticacao) {
        // Materializa a sessão antes de o template grande enviar os primeiros bytes.
        csrfToken.getToken();
        modelo.addAttribute("bibliotecas", portal.listarPublicas());
        modelo.addAttribute("privadas", portal.listarPrivadas(autenticacao));
        return "portal/bibliotecas/galeria";
    }

    /** Encerra somente o contexto institucional, preservando a conta autenticada. */
    @PostMapping("/bibliotecas/sair")
    public String voltarAoPortal(Authentication autenticacao) {
        usuarioAutenticado.atualizarAutorizacaoPortal(autenticacao);
        return "redirect:/portal";
    }

    /**
     * Mantém compatibilidade com links antigos sem alterar sessão ou persistência.
     * A entrada efetiva exige POST com CSRF em {@link #acessar}.
     */
    @GetMapping("/bibliotecas/{slug}/login")
    public String acessoLegado(@PathVariable String slug) {
        BibliotecaPortalResponse biblioteca = portal.obterPublicaAtiva(slug);
        return redirecionarCadastro(biblioteca.slug());
    }

    @PostMapping("/bibliotecas/{slug}/acessar")
    public String acessar(
            @PathVariable String slug,
            Authentication autenticacao,
            HttpSession sessao) {
        BibliotecaPortalResponse biblioteca = portal.obterParaAcesso(slug, autenticacao);
        return usuarioAutenticado.localizar(autenticacao)
                .filter(usuario -> Boolean.TRUE.equals(usuario.getAtivo()))
                .map(usuario -> {
                    var vinculo = vinculos.garantirVinculoParaEntrada(usuario, biblioteca.slug());
                    contextoBiblioteca.selecionar(sessao, biblioteca.slug());
                    usuarioAutenticado.atualizarPerfilInstitucional(
                            autenticacao,
                            vinculo);
                    return "redirect:/inicio";
                })
                .orElseGet(() -> redirecionarCadastro(biblioteca.slug()));
    }

    @GetMapping("/bibliotecas/{slug}/cadastro")
    public String cadastrar(@PathVariable String slug) {
        BibliotecaPortalResponse biblioteca = portal.obterPublicaAtiva(slug);
        return redirecionarCadastro(biblioteca.slug());
    }

    private String redirecionarCadastro(String slug) {
        String destino = UriComponentsBuilder.fromPath("/cadastro")
                .queryParam("biblioteca", slug)
                .queryParam("origem", "portal")
                .build()
                .encode()
                .toUriString();
        return "redirect:" + destino;
    }
}

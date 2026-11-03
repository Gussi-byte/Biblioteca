package com.library.demo.compartilhado.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.library.demo.acervo.web.controller.RepositorioController;
import com.library.demo.preferencia.aplicacao.dto.ConfiguracaoVisualResponse;
import com.library.demo.preferencia.aplicacao.dto.IdentidadeVisualResponse;
import com.library.demo.preferencia.aplicacao.ConfiguracaoVisualService;
import com.library.demo.preferencia.aplicacao.IdentidadeVisualService;

/** Disponibiliza o tema somente aos controllers que renderizam páginas. */
@ControllerAdvice(assignableTypes = {
        ControladorWeb.class,
        RepositorioController.class
})
public class AtributosVisuaisGlobais {

    private static final String GOOGLE_OAUTH_DESATIVADO =
            "google-cliente-desativado";

    private final ConfiguracaoVisualService configuracaoVisual;
    private final IdentidadeVisualService identidadeVisual;
    private final String versaoAplicacao;
    private final boolean googleOAuthHabilitado;

    public AtributosVisuaisGlobais(
            ConfiguracaoVisualService configuracaoVisual,
            IdentidadeVisualService identidadeVisual,
            @Value("${biblioteca.versao}") String versaoAplicacao,
            @Value("${spring.security.oauth2.client.registration.google.client-id:google-cliente-desativado}")
            String googleClientId) {
        this.configuracaoVisual = configuracaoVisual;
        this.identidadeVisual = identidadeVisual;
        this.versaoAplicacao = versaoAplicacao;
        this.googleOAuthHabilitado = googleClientId != null
                && !googleClientId.isBlank()
                && !GOOGLE_OAUTH_DESATIVADO.equals(googleClientId.trim());
    }

    @ModelAttribute("configuracaoVisual")
    public ConfiguracaoVisualResponse adicionarConfiguracaoVisual() {
        return configuracaoVisual.obter();
    }

    @ModelAttribute("identidadeVisual")
    public IdentidadeVisualResponse adicionarIdentidadeVisual() {
        return identidadeVisual.obter();
    }

    @ModelAttribute("versaoAplicacao")
    public String adicionarVersaoAplicacao() {
        return versaoAplicacao;
    }

    @ModelAttribute("googleOAuthHabilitado")
    public boolean adicionarDisponibilidadeGoogleOAuth() {
        return googleOAuthHabilitado;
    }
}

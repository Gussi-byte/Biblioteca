package com.library.demo.preferencia.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.library.demo.compartilhado.web.PaginaComIdentidadeVisual;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.aplicacao.dto.ApresentacaoBibliotecaResponse;
import com.library.demo.preferencia.aplicacao.ConfiguracaoVisualService;
import com.library.demo.preferencia.aplicacao.IdentidadeVisualService;
import com.library.demo.preferencia.aplicacao.dto.ConfiguracaoVisualResponse;
import com.library.demo.preferencia.aplicacao.dto.IdentidadeVisualResponse;

/** Disponibiliza a identidade somente às páginas institucionais marcadas. */
@ControllerAdvice(assignableTypes = PaginaComIdentidadeVisual.class)
public class AtributosVisuaisGlobais {

    private static final String GOOGLE_OAUTH_DESATIVADO =
            "google-cliente-desativado";

    private final ConfiguracaoVisualService configuracaoVisual;
    private final IdentidadeVisualService identidadeVisual;
    private final boolean googleOAuthHabilitado;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public AtributosVisuaisGlobais(
            ConfiguracaoVisualService configuracaoVisual,
            IdentidadeVisualService identidadeVisual,
            ServicoBibliotecaAtual bibliotecaAtual,
            @Value("${spring.security.oauth2.client.registration.google.client-id:google-cliente-desativado}")
            String googleClientId) {
        this.configuracaoVisual = configuracaoVisual;
        this.identidadeVisual = identidadeVisual;
        this.bibliotecaAtual = bibliotecaAtual;
        this.googleOAuthHabilitado = googleClientId != null
                && !googleClientId.isBlank()
                && !GOOGLE_OAUTH_DESATIVADO.equals(googleClientId.trim());
    }

    @ModelAttribute("configuracaoVisual")
    public ConfiguracaoVisualResponse adicionarConfiguracaoVisual() {
        return configuracaoVisual.obter();
    }

    @ModelAttribute("apresentacaoBiblioteca")
    public ApresentacaoBibliotecaResponse adicionarApresentacaoBiblioteca() {
        return ApresentacaoBibliotecaResponse.de(bibliotecaAtual.obter());
    }

    @ModelAttribute("identidadeVisual")
    public IdentidadeVisualResponse adicionarIdentidadeVisual() {
        return identidadeVisual.obter();
    }

    @ModelAttribute("googleOAuthHabilitado")
    public boolean adicionarDisponibilidadeGoogleOAuth() {
        return googleOAuthHabilitado;
    }
}

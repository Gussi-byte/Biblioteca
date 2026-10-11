package com.library.demo.compartilhado.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.library.demo.acervo.controller.RepositorioController;
import com.library.demo.preferencia.dto.ConfiguracaoVisualRespostaDTO;
import com.library.demo.preferencia.dto.IdentidadeVisualRespostaDTO;
import com.library.demo.preferencia.service.ConfiguracaoVisualService;
import com.library.demo.preferencia.service.IdentidadeVisualService;

/** Disponibiliza o tema somente aos controllers que renderizam páginas. */
@ControllerAdvice(assignableTypes = {
        ControladorWeb.class,
        RepositorioController.class
})
public class AtributosVisuaisGlobais {

    private final ConfiguracaoVisualService configuracaoVisual;
    private final IdentidadeVisualService identidadeVisual;
    private final String versaoAplicacao;

    public AtributosVisuaisGlobais(
            ConfiguracaoVisualService configuracaoVisual,
            IdentidadeVisualService identidadeVisual,
            @Value("${biblioteca.versao}") String versaoAplicacao) {
        this.configuracaoVisual = configuracaoVisual;
        this.identidadeVisual = identidadeVisual;
        this.versaoAplicacao = versaoAplicacao;
    }

    @ModelAttribute("configuracaoVisual")
    public ConfiguracaoVisualRespostaDTO adicionarConfiguracaoVisual() {
        return configuracaoVisual.obter();
    }

    @ModelAttribute("identidadeVisual")
    public IdentidadeVisualRespostaDTO adicionarIdentidadeVisual() {
        return identidadeVisual.obter();
    }

    @ModelAttribute("versaoAplicacao")
    public String adicionarVersaoAplicacao() {
        return versaoAplicacao;
    }
}

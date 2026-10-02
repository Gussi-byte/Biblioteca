package com.library.demo.shared.web;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.library.demo.acervo.controller.RepositorioController;
import com.library.demo.preferencia.dto.ConfiguracaoVisualRespostaDTO;
import com.library.demo.preferencia.dto.IdentidadeVisualRespostaDTO;
import com.library.demo.preferencia.service.ConfiguracaoVisualService;
import com.library.demo.preferencia.service.IdentidadeVisualService;

/** Disponibiliza o tema somente aos controllers que renderizam páginas. */
@ControllerAdvice(assignableTypes = {
        WebController.class,
        RepositorioController.class
})
public class ConfiguracaoVisualControllerAdvice {

    private final ConfiguracaoVisualService configuracaoVisual;
    private final IdentidadeVisualService identidadeVisual;

    public ConfiguracaoVisualControllerAdvice(
            ConfiguracaoVisualService configuracaoVisual,
            IdentidadeVisualService identidadeVisual) {
        this.configuracaoVisual = configuracaoVisual;
        this.identidadeVisual = identidadeVisual;
    }

    @ModelAttribute("configuracaoVisual")
    public ConfiguracaoVisualRespostaDTO adicionarConfiguracaoVisual() {
        return configuracaoVisual.obter();
    }

    @ModelAttribute("identidadeVisual")
    public IdentidadeVisualRespostaDTO adicionarIdentidadeVisual() {
        return identidadeVisual.obter();
    }
}

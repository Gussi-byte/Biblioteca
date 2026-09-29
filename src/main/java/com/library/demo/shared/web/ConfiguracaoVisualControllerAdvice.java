package com.library.demo.shared.web;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.library.demo.acervo.controller.RepositorioController;
import com.library.demo.preferencia.dto.ConfiguracaoVisualRespostaDTO;
import com.library.demo.preferencia.service.ConfiguracaoVisualService;

/** Disponibiliza o tema somente aos controllers que renderizam páginas. */
@ControllerAdvice(assignableTypes = {
        WebController.class,
        RepositorioController.class
})
public class ConfiguracaoVisualControllerAdvice {

    private final ConfiguracaoVisualService configuracaoVisual;

    public ConfiguracaoVisualControllerAdvice(
            ConfiguracaoVisualService configuracaoVisual) {
        this.configuracaoVisual = configuracaoVisual;
    }

    @ModelAttribute("configuracaoVisual")
    public ConfiguracaoVisualRespostaDTO adicionarConfiguracaoVisual() {
        return configuracaoVisual.obter();
    }
}

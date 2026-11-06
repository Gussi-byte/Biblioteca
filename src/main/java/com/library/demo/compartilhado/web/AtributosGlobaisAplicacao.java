package com.library.demo.compartilhado.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Disponibiliza metadados da aplicação sem carregar identidade institucional. */
@ControllerAdvice
public class AtributosGlobaisAplicacao {

    private final String versaoAplicacao;

    public AtributosGlobaisAplicacao(
            @Value("${biblioteca.versao}") String versaoAplicacao) {
        this.versaoAplicacao = versaoAplicacao;
    }

    @ModelAttribute("versaoAplicacao")
    public String adicionarVersaoAplicacao() {
        return versaoAplicacao;
    }
}

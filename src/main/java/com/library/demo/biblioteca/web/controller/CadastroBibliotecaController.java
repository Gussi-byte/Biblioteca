package com.library.demo.biblioteca.web.controller;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Exibe a prévia de cadastro; não cria bibliotecas, vínculos nem solicitações. */
@Controller
public class CadastroBibliotecaController {
    @GetMapping("/portal/bibliotecas/criar")
    public String exibir(CsrfToken csrf) {
        csrf.getToken();
        return "portal/bibliotecas/criar";
    }
}

package com.library.demo.biblioteca.web.controller;

import com.library.demo.biblioteca.aplicacao.AcessoBibliotecaPrivada;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Exibe o formulário e a prévia; comandos são tratados pela API de solicitações. */
@Controller
public class CadastroBibliotecaController {
    private final AcessoBibliotecaPrivada contas;
    public CadastroBibliotecaController(AcessoBibliotecaPrivada contas) { this.contas = contas; }
    @GetMapping("/portal/bibliotecas/criar")
    public String exibir(CsrfToken csrf, Model modelo,
            Authentication autenticacao) {
        modelo.addAttribute("contaAutenticada", contas.contaAtiva(autenticacao).isPresent());
        csrf.getToken();
        return "portal/bibliotecas/criar";
    }
}

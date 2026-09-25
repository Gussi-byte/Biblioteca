package com.library.demo.shared.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Mapeia as rotas de navegação para seus templates Thymeleaf. */
@Controller
public class WebController {

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/acervo")
    public String acervo() {
        return "acervo";
    }

    @GetMapping("/estante/{id}")
    public String estante() {
        return "estante";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/cadastro")
    public String cadastro() {
        return "cadastro";
    }

    @GetMapping("/emprestimos")
    public String emprestimos() {
        return "emprestimos";
    }

    @GetMapping("/perfil")
    public String perfil() {
        return "perfil";
    }
}

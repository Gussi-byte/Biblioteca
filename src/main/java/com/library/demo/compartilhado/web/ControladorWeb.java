package com.library.demo.compartilhado.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Mapeia as rotas de navegação para seus templates Thymeleaf. */
@Controller
public class ControladorWeb implements PaginaComIdentidadeVisual {

    @GetMapping("/inicio")
    public String index() {
        return "biblioteca/inicio";
    }

    @GetMapping("/acervo")
    public String acervo() {
        return "biblioteca/acervo/catalogo";
    }

    @GetMapping("/estante/{id}")
    public String estante() {
        return "biblioteca/acervo/estante";
    }

    @GetMapping("/login")
    public String login() {
        return "portal/autenticacao/login";
    }

    @GetMapping("/cadastro")
    public String cadastro() {
        return "portal/autenticacao/cadastro";
    }

    @GetMapping("/emprestimos")
    public String emprestimos() {
        return "biblioteca/circulacao/emprestimos";
    }

    @GetMapping("/perfil")
    public String perfil() {
        return "biblioteca/usuario/perfil/pagina";
    }

    @GetMapping("/usuarios")
    public String usuarios() {
        return "biblioteca/usuario/gestao";
    }
}

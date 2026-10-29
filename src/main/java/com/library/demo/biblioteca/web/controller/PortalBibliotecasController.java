package com.library.demo.biblioteca.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.util.UriComponentsBuilder;

import com.library.demo.biblioteca.aplicacao.PortalBibliotecasService;
import com.library.demo.biblioteca.aplicacao.dto.BibliotecaPortalResponse;

/** Porta pública e neutra para descoberta e acesso às bibliotecas. */
@Controller
public class PortalBibliotecasController {

    private final PortalBibliotecasService portal;

    public PortalBibliotecasController(PortalBibliotecasService portal) {
        this.portal = portal;
    }

    @GetMapping({"/", "/portal"})
    public String exibirPortal(Model modelo) {
        var bibliotecas = portal.listarPublicas();
        modelo.addAttribute("bibliotecas", bibliotecas);
        modelo.addAttribute("totalBibliotecas", bibliotecas.size());
        return "portal";
    }

    @GetMapping("/bibliotecas/{slug}/login")
    public String acessar(@PathVariable String slug) {
        BibliotecaPortalResponse biblioteca = portal.obterPublicaAtiva(slug);
        return redirecionar("/login", biblioteca.slug());
    }

    @GetMapping("/bibliotecas/{slug}/cadastro")
    public String cadastrar(@PathVariable String slug) {
        BibliotecaPortalResponse biblioteca = portal.obterPublicaAtiva(slug);
        return redirecionar("/cadastro", biblioteca.slug());
    }

    private String redirecionar(String caminho, String slug) {
        String destino = UriComponentsBuilder.fromPath(caminho)
                .queryParam("biblioteca", slug)
                .build()
                .encode()
                .toUriString();
        return "redirect:" + destino;
    }
}

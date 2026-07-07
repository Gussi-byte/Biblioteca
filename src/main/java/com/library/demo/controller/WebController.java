package com.library.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class WebController {

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/teste")
    @ResponseBody
    public String teste() {
        return "Controller carregado";
    }

    @GetMapping("/acervo")
    public String acervo() {
        return "acervo";
    }

    @GetMapping("/repositorio")
    public String repositorio() {
        return "repositorio";
    }
}
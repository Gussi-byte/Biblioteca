package com.library.demo.biblioteca.web.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.biblioteca.aplicacao.ConsultaBibliotecasAdministracaoService;
import com.library.demo.biblioteca.aplicacao.dto.BibliotecasAdministracaoResponse;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;
import com.library.demo.biblioteca.aplicacao.dto.OrdenacaoBibliotecas;

/** Leitura restrita à administração global, sem alterar bibliotecas ou vínculos. */
@RestController
@RequestMapping("/portal/administracao/bibliotecas")
public class BibliotecasAdministracaoRestController {
    private final ConsultaBibliotecasAdministracaoService consulta;

    public BibliotecasAdministracaoRestController(ConsultaBibliotecasAdministracaoService consulta) {
        this.consulta = consulta;
    }

    @GetMapping("/dados")
    public ResponseEntity<BibliotecasAdministracaoResponse> consultar(Authentication autenticacao,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "12") int tamanho,
            @RequestParam(required = false) VisibilidadeBiblioteca visibilidade,
            @RequestParam(required = false) Boolean ativa,
            @RequestParam(defaultValue = "") String busca,
            @RequestParam(defaultValue = "NOME_ASC") OrdenacaoBibliotecas ordem) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(consulta.consultar(autenticacao, pagina, tamanho, visibilidade, ativa, busca, ordem));
    }
}

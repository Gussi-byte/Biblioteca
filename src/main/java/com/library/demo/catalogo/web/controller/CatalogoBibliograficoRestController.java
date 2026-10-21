package com.library.demo.catalogo.web.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.catalogo.aplicacao.CadastroCatalogoService;
import com.library.demo.catalogo.aplicacao.ConsultaCatalogoService;
import com.library.demo.catalogo.aplicacao.dto.edicao.EdicaoResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.obra.ObraCriacaoRequest;
import com.library.demo.catalogo.aplicacao.dto.obra.ObraResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.PaginaResponse;

import jakarta.validation.Valid;

/** API de consulta e cadastro do catalogo bibliografico compartilhado. */
@RestController
@RequestMapping("/api/admin/acervo/obras-bibliograficas")
public class CatalogoBibliograficoRestController {

    private final CadastroCatalogoService cadastro;
    private final ConsultaCatalogoService consulta;

    public CatalogoBibliograficoRestController(
            CadastroCatalogoService cadastro,
            ConsultaCatalogoService consulta) {
        this.cadastro = cadastro;
        this.consulta = consulta;
    }

    @PostMapping
    public ResponseEntity<ObraResumoResponse> cadastrar(
            @Valid @RequestBody ObraCriacaoRequest dados) {
        ObraResumoResponse obra = cadastro.cadastrar(dados);
        return ResponseEntity
                .created(URI.create(
                        "/api/admin/acervo/obras-bibliograficas/" + obra.id()))
                .body(obra);
    }

    @GetMapping
    public PaginaResponse<ObraResumoResponse> pesquisar(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) Integer pagina,
            @RequestParam(required = false) Integer tamanho) {
        return consulta.pesquisar(termo, pagina, tamanho);
    }

    @GetMapping("/{obraId}")
    public ObraResumoResponse detalhar(@PathVariable Long obraId) {
        return consulta.detalhar(obraId);
    }

    @GetMapping("/{obraId}/edicoes")
    public List<EdicaoResumoResponse> listarEdicoes(@PathVariable Long obraId) {
        return consulta.listarEdicoes(obraId);
    }
}

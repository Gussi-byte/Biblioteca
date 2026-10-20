package com.library.demo.acervo.controller;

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

import com.library.demo.acervo.dto.EdicaoCatalogoResumoDTO;
import com.library.demo.acervo.dto.NovaObraBibliograficaDTO;
import com.library.demo.acervo.dto.ObraBibliograficaResumoDTO;
import com.library.demo.acervo.dto.PaginaDTO;
import com.library.demo.acervo.service.CatalogoBibliograficoService;

import jakarta.validation.Valid;

/** API de consulta e cadastro do catálogo bibliográfico compartilhado. */
@RestController
@RequestMapping("/api/admin/acervo/obras-bibliograficas")
public class CatalogoBibliograficoRestController {

    private final CatalogoBibliograficoService catalogo;

    public CatalogoBibliograficoRestController(CatalogoBibliograficoService catalogo) {
        this.catalogo = catalogo;
    }

    @PostMapping
    public ResponseEntity<ObraBibliograficaResumoDTO> cadastrar(
            @Valid @RequestBody NovaObraBibliograficaDTO dados) {
        ObraBibliograficaResumoDTO obra = catalogo.cadastrar(dados);
        return ResponseEntity
                .created(URI.create("/api/admin/acervo/obras-bibliograficas/" + obra.id()))
                .body(obra);
    }

    @GetMapping
    public PaginaDTO<ObraBibliograficaResumoDTO> pesquisar(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) Integer pagina,
            @RequestParam(required = false) Integer tamanho) {
        return catalogo.pesquisar(termo, pagina, tamanho);
    }

    @GetMapping("/{obraId}")
    public ObraBibliograficaResumoDTO detalhar(@PathVariable Long obraId) {
        return catalogo.detalhar(obraId);
    }

    @GetMapping("/{obraId}/edicoes")
    public List<EdicaoCatalogoResumoDTO> listarEdicoes(@PathVariable Long obraId) {
        return catalogo.listarEdicoes(obraId);
    }
}

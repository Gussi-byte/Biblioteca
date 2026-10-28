package com.library.demo.catalogo.web.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.catalogo.aplicacao.ConsultaCatalogoExternoService;
import com.library.demo.catalogo.aplicacao.dto.PaginaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaDetalheResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaResumoResponse;

/** API administrativa que protege e reduz consultas feitas a Open Library. */
@RestController
@RequestMapping("/api/admin/acervo/catalogo-externo/open-library/obras")
public class CatalogoExternoRestController {

    private final ConsultaCatalogoExternoService consulta;

    public CatalogoExternoRestController(ConsultaCatalogoExternoService consulta) {
        this.consulta = consulta;
    }

    @GetMapping
    public ResponseEntity<PaginaResponse<ObraExternaResumoResponse>> pesquisar(
            @RequestParam String termo,
            @RequestParam(required = false) Integer pagina,
            @RequestParam(required = false) Integer tamanho) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(consulta.pesquisar(termo, pagina, tamanho));
    }

    @GetMapping("/{obraExternaId}/edicoes")
    public ResponseEntity<PaginaResponse<EdicaoExternaResumoResponse>> listarEdicoes(
            @PathVariable String obraExternaId,
            @RequestParam(required = false) Integer pagina,
            @RequestParam(required = false) Integer tamanho) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(consulta.listarEdicoes(obraExternaId, pagina, tamanho));
    }

    @GetMapping("/{obraExternaId}")
    public ResponseEntity<ObraExternaDetalheResponse> detalhar(
            @PathVariable String obraExternaId) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(consulta.detalhar(obraExternaId));
    }

    @GetMapping("/{obraExternaId}/edicoes/{edicaoExternaId}")
    public ResponseEntity<EdicaoExternaResumoResponse> detalharEdicao(
            @PathVariable String obraExternaId,
            @PathVariable String edicaoExternaId) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(consulta.detalharEdicao(
                        obraExternaId,
                        edicaoExternaId));
    }
}

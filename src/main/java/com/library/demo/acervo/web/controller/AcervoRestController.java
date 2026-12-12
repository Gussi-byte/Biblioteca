package com.library.demo.acervo.web.controller;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.util.MultiValueMap;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.acervo.aplicacao.ConsultaAcervoService;
import com.library.demo.acervo.dominio.ConsultaCatalogo;
import com.library.demo.acervo.aplicacao.dto.FiltrosAcervoResponse;
import com.library.demo.acervo.aplicacao.dto.PaginaAcervoResponse;
import com.library.demo.acervo.aplicacao.dto.item.ObraAcervoResponse;
import com.library.demo.catalogo.dominio.TipoObra;

/** Contrato público limitado e sempre restrito à instituição da navegação. */
@RestController
@RequestMapping("/api/acervo")
public class AcervoRestController {
    private final ConsultaAcervoService acervoService;

    public AcervoRestController(ConsultaAcervoService acervoService) {
        this.acervoService = acervoService;
    }

    @GetMapping
    public ResponseEntity<PaginaAcervoResponse> listarObras(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "12") int tamanho,
            @RequestParam(defaultValue = "") String termo,
            @RequestParam(defaultValue = "livre") String campo,
            @RequestParam(required = false) List<TipoObra> tipos,
            @RequestParam(required = false) List<String> periodos,
            @RequestParam MultiValueMap<String, String> parametros,
            @RequestParam(defaultValue = "titulo") String ordem) {
        var filtro = new ConsultaCatalogo(pagina, tamanho, termo, campo, tipos, periodos, parametros.get("categorias"), ordem);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(acervoService.listarObras(filtro));
    }

    @GetMapping("/filtros")
    public ResponseEntity<FiltrosAcervoResponse> filtros(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "30") int tamanho) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(acervoService.filtros(pagina, tamanho));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ObraAcervoResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(acervoService.buscarPorId(id));
    }
}

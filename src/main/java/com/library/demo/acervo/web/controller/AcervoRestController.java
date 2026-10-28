package com.library.demo.acervo.web.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.acervo.aplicacao.ConsultaAcervoService;
import com.library.demo.acervo.aplicacao.dto.item.ObraAcervoResponse;

/**
 * Expõe a consulta pública do acervo em um formato estável para as telas.
 * A montagem dos DTOs permanece no serviço para que o controller cuide apenas
 * do contrato HTTP.
 */
@RestController
@RequestMapping("/api/acervo")
public class AcervoRestController {

    private final ConsultaAcervoService acervoService;

    public AcervoRestController(ConsultaAcervoService acervoService) {
        this.acervoService = acervoService;
    }

    @GetMapping
    public ResponseEntity<List<ObraAcervoResponse>> listarObras() {

        List<ObraAcervoResponse> obras = acervoService.listarObras();

        return ResponseEntity.ok(obras);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ObraAcervoResponse> buscarPorId(
            @PathVariable Long id) {

        ObraAcervoResponse obra = acervoService.buscarPorId(id);

        return ResponseEntity.ok(obra);
    }
}

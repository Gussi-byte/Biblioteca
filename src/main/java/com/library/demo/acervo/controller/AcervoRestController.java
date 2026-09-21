package com.library.demo.acervo.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.acervo.dto.ObraAcervoDTO;
import com.library.demo.acervo.service.AcervoService;

@RestController
@RequestMapping("/api/acervo")
public class AcervoRestController {

    private final AcervoService acervoService;

    public AcervoRestController(AcervoService acervoService) {
        this.acervoService = acervoService;
    }

    @GetMapping
    public ResponseEntity<List<ObraAcervoDTO>> listarObras() {

        List<ObraAcervoDTO> obras = acervoService.listarObras();

        return ResponseEntity.ok(obras);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ObraAcervoDTO> buscarPorId(
            @PathVariable Long id) {

        ObraAcervoDTO obra = acervoService.buscarPorId(id);

        return ResponseEntity.ok(obra);
    }
}

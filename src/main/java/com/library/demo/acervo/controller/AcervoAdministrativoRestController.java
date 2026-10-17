package com.library.demo.acervo.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.acervo.dto.EdicaoAcervoCriadaDTO;
import com.library.demo.acervo.dto.AlterarSituacaoRegistroDTO;
import com.library.demo.acervo.dto.ExemplarCriadoDTO;
import com.library.demo.acervo.dto.NovaEdicaoAcervoDTO;
import com.library.demo.acervo.dto.NovoExemplarDTO;
import com.library.demo.acervo.dto.NovoRegistroAcervoDTO;
import com.library.demo.acervo.dto.RegistroAcervoCriadoDTO;
import com.library.demo.acervo.dto.RegistroAcervoDetalheDTO;
import com.library.demo.acervo.dto.SituacaoRegistroAcervoDTO;
import com.library.demo.acervo.service.AcervoAdministrativoService;

import jakarta.validation.Valid;

/** API administrativa do novo modelo de catálogo e acervo. */
@RestController
@RequestMapping("/api/admin/acervo")
public class AcervoAdministrativoRestController {

    private final AcervoAdministrativoService acervo;

    public AcervoAdministrativoRestController(AcervoAdministrativoService acervo) {
        this.acervo = acervo;
    }

    @PostMapping("/obras-bibliograficas/{obraId}/edicoes")
    public ResponseEntity<EdicaoAcervoCriadaDTO> cadastrarEdicao(
            @PathVariable Long obraId,
            @Valid @RequestBody NovaEdicaoAcervoDTO dados) {
        EdicaoAcervoCriadaDTO criada = acervo.cadastrarEdicao(obraId, dados);
        return ResponseEntity
                .created(URI.create("/api/admin/acervo/registros/" + criada.registroAcervoId()))
                .body(criada);
    }

    @PostMapping("/edicoes/{edicaoId}/registros")
    public ResponseEntity<RegistroAcervoCriadoDTO> registrarEdicaoExistente(
            @PathVariable Long edicaoId,
            @Valid @RequestBody NovoRegistroAcervoDTO dados) {
        RegistroAcervoCriadoDTO criado = acervo.registrarEdicaoExistente(edicaoId, dados);
        return ResponseEntity
                .created(URI.create("/api/admin/acervo/registros/" + criado.registroAcervoId()))
                .body(criado);
    }

    @PostMapping("/registros/{registroId}/exemplares")
    public ResponseEntity<ExemplarCriadoDTO> cadastrarExemplar(
            @PathVariable Long registroId,
            @Valid @RequestBody NovoExemplarDTO dados) {
        ExemplarCriadoDTO criado = acervo.cadastrarExemplar(registroId, dados);
        return ResponseEntity
                .created(URI.create("/api/admin/acervo/registros/" + registroId))
                .body(criado);
    }

    @GetMapping("/registros/{registroId}")
    public RegistroAcervoDetalheDTO detalharRegistro(
            @PathVariable Long registroId) {
        return acervo.detalharRegistro(registroId);
    }

    @PutMapping("/registros/{registroId}/situacao")
    public SituacaoRegistroAcervoDTO alterarSituacao(
            @PathVariable Long registroId,
            @Valid @RequestBody AlterarSituacaoRegistroDTO dados) {
        return acervo.alterarSituacao(registroId, dados);
    }
}

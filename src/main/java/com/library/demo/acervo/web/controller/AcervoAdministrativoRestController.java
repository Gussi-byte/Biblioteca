package com.library.demo.acervo.web.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.acervo.aplicacao.CadastroAcervoService;
import com.library.demo.acervo.aplicacao.GestaoExemplarService;
import com.library.demo.acervo.aplicacao.GestaoRegistroService;
import com.library.demo.acervo.aplicacao.dto.edicao.EdicaoCriacaoResponse;
import com.library.demo.acervo.aplicacao.dto.edicao.EdicaoCriacaoRequest;
import com.library.demo.acervo.aplicacao.dto.exemplar.ExemplarCriacaoResponse;
import com.library.demo.acervo.aplicacao.dto.exemplar.ExemplarCriacaoRequest;
import com.library.demo.acervo.aplicacao.dto.registro.RegistroSituacaoAtualizacaoRequest;
import com.library.demo.acervo.aplicacao.dto.registro.RegistroCriacaoRequest;
import com.library.demo.acervo.aplicacao.dto.registro.RegistroCriacaoResponse;
import com.library.demo.acervo.aplicacao.dto.registro.RegistroDetalheResponse;
import com.library.demo.acervo.aplicacao.dto.registro.RegistroSituacaoResponse;

import jakarta.validation.Valid;

/** API administrativa do novo modelo de catálogo e acervo. */
@RestController
@RequestMapping("/api/admin/acervo")
public class AcervoAdministrativoRestController {

    private final CadastroAcervoService cadastro;
    private final GestaoExemplarService exemplares;
    private final GestaoRegistroService registros;

    public AcervoAdministrativoRestController(
            CadastroAcervoService cadastro,
            GestaoExemplarService exemplares,
            GestaoRegistroService registros) {
        this.cadastro = cadastro;
        this.exemplares = exemplares;
        this.registros = registros;
    }

    @PostMapping("/obras-bibliograficas/{obraId}/edicoes")
    public ResponseEntity<EdicaoCriacaoResponse> cadastrarEdicao(
            @PathVariable Long obraId,
            @Valid @RequestBody EdicaoCriacaoRequest dados) {
        EdicaoCriacaoResponse criada = cadastro.cadastrarEdicao(obraId, dados);
        return ResponseEntity
                .created(URI.create("/api/admin/acervo/registros/" + criada.registroAcervoId()))
                .body(criada);
    }

    @PostMapping("/edicoes/{edicaoId}/registros")
    public ResponseEntity<RegistroCriacaoResponse> registrarEdicaoExistente(
            @PathVariable Long edicaoId,
            @Valid @RequestBody RegistroCriacaoRequest dados) {
        RegistroCriacaoResponse criado = cadastro.registrarEdicaoExistente(edicaoId, dados);
        return ResponseEntity
                .created(URI.create("/api/admin/acervo/registros/" + criado.registroAcervoId()))
                .body(criado);
    }

    @PostMapping("/registros/{registroId}/exemplares")
    public ResponseEntity<ExemplarCriacaoResponse> cadastrarExemplar(
            @PathVariable Long registroId,
            @Valid @RequestBody ExemplarCriacaoRequest dados) {
        ExemplarCriacaoResponse criado = exemplares.cadastrarExemplar(registroId, dados);
        return ResponseEntity
                .created(URI.create("/api/admin/acervo/registros/" + registroId))
                .body(criado);
    }

    @GetMapping("/registros/{registroId}")
    public RegistroDetalheResponse detalharRegistro(
            @PathVariable Long registroId) {
        return registros.detalharRegistro(registroId);
    }

    @PutMapping("/registros/{registroId}/situacao")
    public RegistroSituacaoResponse alterarSituacao(
            @PathVariable Long registroId,
            @Valid @RequestBody RegistroSituacaoAtualizacaoRequest dados) {
        return registros.alterarSituacao(registroId, dados);
    }
}

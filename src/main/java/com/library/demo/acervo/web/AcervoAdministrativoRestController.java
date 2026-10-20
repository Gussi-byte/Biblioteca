package com.library.demo.acervo.web;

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
import com.library.demo.acervo.web.dto.edicao.EdicaoCriadaResponse;
import com.library.demo.acervo.web.dto.edicao.NovaEdicaoRequest;
import com.library.demo.acervo.web.dto.exemplar.ExemplarCriadoResponse;
import com.library.demo.acervo.web.dto.exemplar.NovoExemplarRequest;
import com.library.demo.acervo.web.dto.registro.AlterarSituacaoRegistroRequest;
import com.library.demo.acervo.web.dto.registro.NovoRegistroRequest;
import com.library.demo.acervo.web.dto.registro.RegistroCriadoResponse;
import com.library.demo.acervo.web.dto.registro.RegistroDetalheResponse;
import com.library.demo.acervo.web.dto.registro.SituacaoRegistroResponse;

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
    public ResponseEntity<EdicaoCriadaResponse> cadastrarEdicao(
            @PathVariable Long obraId,
            @Valid @RequestBody NovaEdicaoRequest dados) {
        EdicaoCriadaResponse criada = cadastro.cadastrarEdicao(obraId, dados);
        return ResponseEntity
                .created(URI.create("/api/admin/acervo/registros/" + criada.registroAcervoId()))
                .body(criada);
    }

    @PostMapping("/edicoes/{edicaoId}/registros")
    public ResponseEntity<RegistroCriadoResponse> registrarEdicaoExistente(
            @PathVariable Long edicaoId,
            @Valid @RequestBody NovoRegistroRequest dados) {
        RegistroCriadoResponse criado = cadastro.registrarEdicaoExistente(edicaoId, dados);
        return ResponseEntity
                .created(URI.create("/api/admin/acervo/registros/" + criado.registroAcervoId()))
                .body(criado);
    }

    @PostMapping("/registros/{registroId}/exemplares")
    public ResponseEntity<ExemplarCriadoResponse> cadastrarExemplar(
            @PathVariable Long registroId,
            @Valid @RequestBody NovoExemplarRequest dados) {
        ExemplarCriadoResponse criado = exemplares.cadastrarExemplar(registroId, dados);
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
    public SituacaoRegistroResponse alterarSituacao(
            @PathVariable Long registroId,
            @Valid @RequestBody AlterarSituacaoRegistroRequest dados) {
        return registros.alterarSituacao(registroId, dados);
    }
}

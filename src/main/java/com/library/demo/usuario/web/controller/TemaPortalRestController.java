package com.library.demo.usuario.web.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.usuario.aplicacao.PreferenciaTemaPortalService;
import com.library.demo.usuario.aplicacao.dto.TemaPortalRequest;
import com.library.demo.usuario.aplicacao.dto.TemaPortalResponse;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import jakarta.validation.Valid;

/** Preferência global da própria conta; não depende de vínculo institucional. */
@RestController
@RequestMapping("/api/usuarios/me/tema-portal")
public class TemaPortalRestController {
    private final FachadaUsuarioAutenticado autenticado;
    private final PreferenciaTemaPortalService temas;

    public TemaPortalRestController(FachadaUsuarioAutenticado autenticado, PreferenciaTemaPortalService temas) {
        this.autenticado = autenticado;
        this.temas = temas;
    }

    @GetMapping
    public ResponseEntity<TemaPortalResponse> consultar() {
        var conta = autenticado.obter();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new TemaPortalResponse(conta.getId(), temas.consultar(conta)));
    }

    @PutMapping
    public ResponseEntity<TemaPortalResponse> salvar(
            @RequestHeader("X-Portal-Conta") Long contaEsperada,
            @Valid @RequestBody TemaPortalRequest dados) {
        var conta = autenticado.obter();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new TemaPortalResponse(conta.getId(), temas.salvar(conta, contaEsperada, dados.tema())));
    }
}

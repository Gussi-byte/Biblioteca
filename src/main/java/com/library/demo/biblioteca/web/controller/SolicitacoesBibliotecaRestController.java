package com.library.demo.biblioteca.web.controller;

import java.util.UUID;
import com.library.demo.biblioteca.aplicacao.*;
import com.library.demo.biblioteca.aplicacao.dto.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/portal/bibliotecas/solicitacoes")
public class SolicitacoesBibliotecaRestController {
    private final ServicoSolicitacoesBiblioteca comandos;
    private final ConsultaSolicitacoesBiblioteca consulta;
    public SolicitacoesBibliotecaRestController(ServicoSolicitacoesBiblioteca comandos, ConsultaSolicitacoesBiblioteca consulta) {
        this.comandos = comandos; this.consulta = consulta;
    }
    @PostMapping
    public ResponseEntity<PedidoBibliotecaResponse> enviar(Authentication autenticacao,
            @RequestBody PedidoBibliotecaRequest pedido) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(comandos.enviar(autenticacao, pedido));
    }
    @GetMapping("/atual")
    public ResponseEntity<PedidoBibliotecaResponse.Situacao> situacao(Authentication autenticacao) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(consulta.minhaSituacao(autenticacao));
    }
    @GetMapping("/{id}")
    public ResponseEntity<PedidoBibliotecaResponse> consultar(Authentication autenticacao, @PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(consulta.meuPedido(autenticacao, id));
    }
    @PostMapping("/{id}/cancelar")
    public ResponseEntity<PedidoBibliotecaResponse> cancelar(Authentication autenticacao, @PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(comandos.cancelar(autenticacao, id));
    }
}

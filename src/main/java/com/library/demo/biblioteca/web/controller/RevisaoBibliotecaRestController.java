package com.library.demo.biblioteca.web.controller;

import java.util.UUID;
import com.library.demo.biblioteca.aplicacao.*;
import com.library.demo.biblioteca.aplicacao.dto.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/portal/administracao/bibliotecas/solicitacoes")
public class RevisaoBibliotecaRestController {
    private final ServicoSolicitacoesBiblioteca comandos;
    private final ConsultaSolicitacoesBiblioteca consulta;
    public RevisaoBibliotecaRestController(ServicoSolicitacoesBiblioteca comandos, ConsultaSolicitacoesBiblioteca consulta) {
        this.comandos = comandos; this.consulta = consulta;
    }
    @GetMapping
    public ResponseEntity<PedidoBibliotecaResponse.Pagina> consultar(Authentication autenticacao,
            @RequestParam(defaultValue="0") int pagina, @RequestParam(defaultValue="12") int tamanho) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(consulta.pendentes(autenticacao, pagina, tamanho));
    }
    @GetMapping("/{id}")
    public ResponseEntity<PedidoBibliotecaResponse> detalhes(Authentication autenticacao, @PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(consulta.detalhes(autenticacao, id));
    }
    @PostMapping("/{id}/decisao")
    public ResponseEntity<PedidoBibliotecaResponse> decidir(Authentication autenticacao, @PathVariable UUID id,
            @RequestBody DecisaoBibliotecaRequest decisao) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(comandos.decidir(autenticacao, id, decisao));
    }
}

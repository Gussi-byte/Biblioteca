package com.library.demo.engajamento.web;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.library.demo.engajamento.aplicacao.PainelEngajamento;
import com.library.demo.engajamento.aplicacao.PainelEngajamentoService;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;

@RestController
@RequestMapping("/portal/administracao/engajamento")
public class EngajamentoPortalController {
    private final AcessoAdministrativoPortal acesso;
    private final PainelEngajamentoService painel;
    public EngajamentoPortalController(AcessoAdministrativoPortal acesso, PainelEngajamentoService painel) {
        this.acesso = acesso; this.painel = painel;
    }
    @GetMapping("/dados")
    public ResponseEntity<PainelEngajamento> dados(Authentication autenticacao) {
        acesso.exigir(autenticacao);
        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(painel.consultar());
    }
}

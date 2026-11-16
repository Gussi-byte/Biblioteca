package com.library.demo.observabilidade.web;

import java.time.Clock;
import java.time.Instant;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.library.demo.observabilidade.aplicacao.ConsultaLogs;
import com.library.demo.observabilidade.aplicacao.PainelLogsService;
import com.library.demo.observabilidade.dominio.NivelLog;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;

import jakarta.servlet.http.HttpServletResponse;

@Controller
@RequestMapping("/portal/administracao/logs")
public class LogsPortalController {
    private final AcessoAdministrativoPortal acesso;
    private final PainelLogsService painel;
    private final Clock relogio;

    public LogsPortalController(AcessoAdministrativoPortal acesso, PainelLogsService painel, Clock relogio) {
        this.acesso = acesso;
        this.painel = painel;
        this.relogio = relogio;
    }

    @GetMapping
    public String pagina(Authentication autenticacao, CsrfToken csrf, HttpServletResponse resposta) {
        acesso.exigir(autenticacao);
        csrf.getToken();
        resposta.setHeader("Cache-Control", "no-store");
        return "portal/administracao/logs";
    }

    @GetMapping("/dados")
    @ResponseBody
    public PainelLogsService.Painel dados(Authentication autenticacao, HttpServletResponse resposta,
            @RequestParam(required = false) Instant de, @RequestParam(required = false) Instant ate,
            @RequestParam(required = false) NivelLog nivel, @RequestParam(defaultValue = "") String codigo,
            @RequestParam(defaultValue = "") String evento, @RequestParam(defaultValue = "") String origem,
            @RequestParam(defaultValue = "") String busca, @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "") String metodo) {
        acesso.exigir(autenticacao);
        resposta.setHeader("Cache-Control", "no-store");
        Instant fim = ate == null ? relogio.instant() : ate;
        return painel.consultar(new ConsultaLogs(de == null ? fim.minusSeconds(86400) : de,
                fim, nivel, codigo, evento, origem, busca, pagina, metodo));
    }

    @GetMapping("/serie")
    @ResponseBody
    public PainelLogsService.Serie serie(Authentication autenticacao, HttpServletResponse resposta,
            @RequestParam Instant de, @RequestParam Instant ate) {
        acesso.exigir(autenticacao);
        resposta.setHeader("Cache-Control", "no-store");
        return painel.consultarSerie(de, ate);
    }
}

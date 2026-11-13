package com.library.demo.biblioteca.web.controller;

import java.time.YearMonth;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.library.demo.biblioteca.aplicacao.RelatorioPortalService;
import com.library.demo.biblioteca.aplicacao.dto.GraficosRelatorioPortal;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;

import jakarta.servlet.http.HttpServletResponse;

@Controller
@RequestMapping("/portal/administracao")
public class RelatorioPortalController {
    private final RelatorioPortalService relatorios;
    private final AcessoAdministrativoPortal acesso;

    public RelatorioPortalController(RelatorioPortalService relatorios, AcessoAdministrativoPortal acesso) {
        this.relatorios = relatorios;
        this.acesso = acesso;
    }

    @GetMapping("/relatorios")
    public String exibir(@RequestParam(required = false) String mes,
            Authentication autenticacao, Model modelo, CsrfToken csrf,
            HttpServletResponse resposta) {
        preparar(mes, autenticacao, modelo, csrf, resposta);
        return "portal/administracao/relatorios";
    }

    @GetMapping
    public String exibirCentral(@RequestParam(required = false) String mes,
            Authentication autenticacao, Model modelo, CsrfToken csrf,
            HttpServletResponse resposta) {
        preparar(mes, autenticacao, modelo, csrf, resposta);
        return "portal/administracao/inicio";
    }

    private void preparar(String mes, Authentication autenticacao, Model modelo,
            CsrfToken csrf, HttpServletResponse resposta) {
        acesso.exigir(autenticacao);
        csrf.getToken();
        resposta.setHeader("Cache-Control", "no-store");
        var relatorio = relatorios.consultar(mes);
        modelo.addAttribute("relatorio", relatorio);
        modelo.addAttribute("graficos", GraficosRelatorioPortal.de(relatorio));
        modelo.addAttribute("mesAtual", YearMonth.now().toString());
    }
}

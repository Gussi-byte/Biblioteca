package com.library.demo.usuario.seguranca;

import java.io.IOException;
import java.util.Set;

import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Ordena mutações/login/logout por sessão, antes de carregar o SecurityContext. */
public class FiltroSerializacaoSessao extends OncePerRequestFilter {
    private static final Set<String> LEITURAS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    @Override
    protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta,
            FilterChain cadeia) throws ServletException, IOException {
        var sessao = requisicao.getSession(false);
        boolean callback = requisicao.getRequestURI().startsWith(requisicao.getContextPath() + "/login/oauth2/code/");
        if (sessao != null && (callback || !LEITURAS.contains(requisicao.getMethod()))) {
            synchronized (sessao) { cadeia.doFilter(requisicao, resposta); }
        } else {
            cadeia.doFilter(requisicao, resposta);
        }
    }
}

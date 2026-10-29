package com.library.demo.usuario.seguranca;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Interrompe autenticações temporariamente limitadas antes do BCrypt. */
public class FiltroLimiteTentativasLogin extends OncePerRequestFilter {

    private static final String RESPOSTA_LIMITE =
            "{\"mensagem\":\"Muitas tentativas. Aguarde antes de tentar novamente.\"}";

    private final ProtecaoTentativasLogin protecao;

    public FiltroLimiteTentativasLogin(ProtecaoTentativasLogin protecao) {
        this.protecao = protecao;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest requisicao) {
        String caminho = requisicao.getRequestURI();
        String contexto = requisicao.getContextPath();
        if (contexto != null && !contexto.isEmpty()
                && caminho.startsWith(contexto)) {
            caminho = caminho.substring(contexto.length());
        }
        return !"POST".equalsIgnoreCase(requisicao.getMethod())
                || !"/login".equals(caminho);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest requisicao,
            HttpServletResponse resposta,
            FilterChain cadeia)
            throws ServletException, IOException {
        String conta = requisicao.getParameter("username");
        String origem = IdentificadorSeguranca.origem(requisicao);
        ProtecaoTentativasLogin.Decisao decisao =
                protecao.verificar(conta, origem);
        if (!decisao.bloqueada()) {
            cadeia.doFilter(requisicao, resposta);
            return;
        }

        resposta.setHeader(
                HttpHeaders.RETRY_AFTER,
                String.valueOf(decisao.segundosRestantes()));
        String aceita = requisicao.getHeader(HttpHeaders.ACCEPT);
        if (aceita != null && aceita.contains(MediaType.APPLICATION_JSON_VALUE)) {
            resposta.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            resposta.setCharacterEncoding(StandardCharsets.UTF_8.name());
            resposta.setContentType(MediaType.APPLICATION_JSON_VALUE);
            resposta.getWriter().write(RESPOSTA_LIMITE);
            return;
        }

        resposta.sendRedirect(
                requisicao.getContextPath() + "/login?limite=true");
    }
}

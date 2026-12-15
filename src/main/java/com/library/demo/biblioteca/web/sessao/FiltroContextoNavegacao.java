package com.library.demo.biblioteca.web.sessao;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import com.library.demo.compartilhado.web.ContextoErroHttp;
import com.library.demo.usuario.seguranca.ContextoNavegacao;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Recusa escritas de abas antigas e estabiliza o contexto durante cada request. */
public class FiltroContextoNavegacao extends OncePerRequestFilter {
    private static final Set<String> LEITURAS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");
    private final ContextoBibliotecaSessao bibliotecas;

    public FiltroContextoNavegacao(ContextoBibliotecaSessao bibliotecas) {
        this.bibliotecas = bibliotecas;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta,
            FilterChain cadeia) throws ServletException, IOException {
        var sessao = requisicao.getSession(false);
        if (sessao == null) {
            cadeia.doFilter(requisicao, resposta);
            return;
        }
        // O filtro de serialização mantém o lock durante mutações/login/logout.
        // Leituras congelam autenticação, instituição e marcador juntas e liberam.
        synchronized (sessao) {
            if (!LEITURAS.contains(requisicao.getMethod())) {
                String esperado = requisicao.getHeader("X-Contexto-Navegacao");
                if (esperado == null) esperado = requisicao.getParameter("_contexto_navegacao");
                // Compatibilidade com clientes de API legados: ausência não
                // seleciona instituição e não dispensa autorização/CSRF.
                String atual;
                try { atual = ContextoNavegacao.obter(sessao); }
                catch (IllegalStateException expirada) { encerrar(requisicao, resposta); return; }
                if (esperado != null && !MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8),
                        atual.getBytes(StandardCharsets.UTF_8))) {
                    recusar(requisicao, resposta);
                    return;
                }
            }
            if (!preparar(requisicao)) { encerrar(requisicao, resposta); return; }
        }
        cadeia.doFilter(requisicao, resposta);
    }

    private boolean preparar(HttpServletRequest requisicao) {
        var sessao = requisicao.getSession(false);
        if (sessao == null) return false;
        try {
            Object contexto = sessao.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
            if (contexto instanceof org.springframework.security.core.context.SecurityContext seguranca) {
                // Não compartilhar um SecurityContext mutável entre requests em voo.
                SecurityContextHolder.setContext(new SecurityContextImpl(seguranca.getAuthentication()));
            }
            bibliotecas.prepararRequisicao(requisicao);
            ContextoNavegacao.prepararRequisicao(requisicao);
            return true;
        } catch (IllegalStateException expirada) {
            return false;
        }
    }

    private void encerrar(HttpServletRequest requisicao, HttpServletResponse resposta) throws IOException {
        SecurityContextHolder.clearContext();
        ContextoErroHttp.classificar(requisicao, "AUTH_SESSION_ENDED", null);
        resposta.setStatus(401);
        resposta.setHeader("Cache-Control", "no-store");
        resposta.setContentType("application/json;charset=UTF-8");
        resposta.getWriter().write("{\"codigo\":\"AUTH_SESSION_ENDED\",\"mensagem\":\"Esta sessão terminou. Entre novamente.\"}");
    }

    private void recusar(HttpServletRequest requisicao, HttpServletResponse resposta) throws IOException {
        ContextoErroHttp.classificar(requisicao, "NAVIGATION_CONTEXT_CHANGED", null);
        resposta.setStatus(409);
        resposta.setHeader("Cache-Control", "no-store");
        if (requisicao.getRequestURI().startsWith(requisicao.getContextPath() + "/api/")) {
            resposta.setContentType("application/json;charset=UTF-8");
            resposta.getWriter().write("{\"codigo\":\"NAVIGATION_CONTEXT_CHANGED\",\"mensagem\":"
                    + "\"A conta ou biblioteca mudou em outra aba. Atualize esta página antes de continuar.\"}");
        } else {
            resposta.setContentType("text/html;charset=UTF-8");
            resposta.getWriter().write("<!doctype html><html lang=\"pt-br\"><meta charset=\"utf-8\">"
                    + "<title>Atualize a página</title><body><h1>Esta página ficou desatualizada</h1>"
                    + "<p>A conta ou biblioteca mudou em outra aba. Reabra a página antes de continuar.</p>"
                    + "<a href=\"/portal\">Voltar para o Pórtico</a></body></html>");
        }
    }
}

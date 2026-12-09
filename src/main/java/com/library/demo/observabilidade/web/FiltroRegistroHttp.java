package com.library.demo.observabilidade.web;

import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.Set;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;

import com.library.demo.compartilhado.web.ContextoErroHttp;
import com.library.demo.compartilhado.web.DiagnosticoConflitoDados;
import com.library.demo.observabilidade.dominio.EventoOperacional;
import com.library.demo.observabilidade.dominio.NivelLog;
import com.library.demo.observabilidade.persistencia.DiarioOperacional;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Um evento por requisição síncrona. Exclui corpos, query strings e headers. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class FiltroRegistroHttp extends OncePerRequestFilter {
    private static final Set<String> METODOS = Set.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS");
    // Apenas caminhos fixos sem parâmetros de usuário podem substituir o curinga /**.
    private static final Set<String> RECURSOS_FIXOS = Set.of("/favicon.ico", "/favicon.png", "/robots.txt",
            "/site.webmanifest", "/manifest.json", "/apple-touch-icon.png", "/apple-touch-icon-precomposed.png",
            "/.well-known/appspecific/com.chrome.devtools.json");
    private final DiarioOperacional diario;
    private final Clock relogio;

    public FiltroRegistroHttp(DiarioOperacional diario, Clock relogio) {
        this.diario = diario;
        this.relogio = relogio;
    }

    @Override protected boolean shouldNotFilter(HttpServletRequest requisicao) {
        String rota = requisicao.getServletPath();
        return List.of("/css/", "/js/", "/img/", "/webjars/", "/uploads/")
                .stream().anyMatch(rota::startsWith) || rota.equals("/error");
    }

    @Override protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta,
            FilterChain cadeia) throws ServletException, IOException {
        long inicio = System.nanoTime();
        String id = ContextoErroHttp.identificar(requisicao);
        resposta.setHeader("X-Request-Id", id);
        int statusFalha = 0;
        try { cadeia.doFilter(requisicao, resposta); }
        catch (ServletException | IOException | RuntimeException erro) {
            statusFalha = 500;
            ContextoErroHttp.classificar(requisicao, "FALHA_NAO_TRATADA", erro);
            throw erro;
        } finally {
            int status = statusFalha == 0 ? resposta.getStatus() : statusFalha;
            // Consultar o painel não deve alimentar sua própria taxa de sucesso.
            boolean consultaSilenciosa = requisicao.getRequestURI().startsWith("/portal/administracao/logs")
                    || requisicao.getRequestURI().equals("/favicon.ico")
                    || requisicao.getRequestURI().equals("/api/engajamento/atividade")
                    || requisicao.getRequestURI().equals("/portal/administracao/engajamento/dados");
            if (!consultaSilenciosa || status >= 400) {
                String metodo = METODOS.contains(requisicao.getMethod()) ? requisicao.getMethod() : "OUTRO";
                String rota = rotaSegura(requisicao);
                String codigo = requisicao.getAttribute(ContextoErroHttp.CODIGO) instanceof String valor
                        ? valor : "HTTP_" + status;
                NivelLog nivel = status >= 500 ? NivelLog.ERROR
                        : status >= 400 || codigo.equals("AUTH_FAILURE") || codigo.equals("AUTH_THROTTLED") ? NivelLog.WARN
                        : metodo.equals("GET") || metodo.equals("HEAD") ? NivelLog.DEBUG : NivelLog.INFO;
                String origem = requisicao.getAttribute(ContextoErroHttp.ORIGEM) instanceof String valor
                        ? valor : origem(requisicao);
                String trace = MDC.get("trace_id");
                if (trace == null || !trace.matches("[a-fA-F0-9]{32}")) trace = null;
                diario.registrar(new EventoOperacional(id, relogio.instant(), nivel, codigo,
                        descricao(requisicao, codigo, status),
                        origem, metodo, rota, status, (System.nanoTime() - inicio) / 1_000_000.0,
                        trace, pilha(requisicao)));
            }
        }
    }

    private String descricao(HttpServletRequest requisicao, String codigo, int status) {
        if ("CONFLITO_DADOS".equals(codigo)
                && requisicao.getAttribute(ContextoErroHttp.DIAGNOSTICO_DADOS) instanceof DiagnosticoConflitoDados diagnostico) {
            return diagnostico.descricao();
        }
        if ("RECURSO_ESTATICO_NAO_ENCONTRADO".equals(codigo)) return "Recurso estático não encontrado.";
        return status >= 500 ? "Falha técnica no processamento HTTP."
                : status >= 400 ? "Requisição recusada ou recurso indisponível." : "Requisição HTTP concluída.";
    }

    private String rotaSegura(HttpServletRequest requisicao) {
        Object padrao = requisicao.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String caminho = requisicao.getRequestURI();
        if ((padrao == null || padrao.toString().equals("/**")) && RECURSOS_FIXOS.contains(caminho)) return caminho;
        // Caminhos não mapeados podem conter e-mails, tokens ou payloads de ataque.
        if (padrao != null) return padrao.toString();
        if (caminho.equals("/login") || caminho.equals("/logout")) return caminho;
        if (caminho.startsWith("/login/oauth2/code/")) return "/login/oauth2/code/{provedor}";
        if (caminho.startsWith("/oauth2/authorization/")) return "/oauth2/authorization/{provedor}";
        return "/(não mapeada)";
    }

    private String origem(HttpServletRequest requisicao) {
        Object manipulador = requisicao.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE);
        if (manipulador instanceof HandlerMethod metodo) return metodo.getBeanType().getName();
        if (manipulador instanceof ResourceHttpRequestHandler) return ResourceHttpRequestHandler.class.getName();
        return "HttpSecurity/Servlet";
    }

    private List<String> pilha(HttpServletRequest requisicao) {
        Object valor = requisicao.getAttribute(ContextoErroHttp.PILHA);
        return valor instanceof List<?> lista ? lista.stream().filter(String.class::isInstance)
                .map(String.class::cast).limit(10).toList() : List.of();
    }
}

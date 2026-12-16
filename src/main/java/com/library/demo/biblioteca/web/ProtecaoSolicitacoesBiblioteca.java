package com.library.demo.biblioteca.web;

import java.lang.reflect.Type;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.io.IOException;
import com.library.demo.biblioteca.aplicacao.*;
import com.library.demo.biblioteca.aplicacao.dto.PedidoBibliotecaRequest;
import com.library.demo.biblioteca.web.controller.*;
import com.library.demo.compartilhado.web.CorpoHttpLimitado;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;
import jakarta.servlet.http.*;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonToken;
import tools.jackson.core.StreamReadConstraints;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.json.JsonMapper;

/** Até dois preparos simultâneos, corpo limitado e taxa local com cardinalidade/validade limitadas. */
@ControllerAdvice(assignableTypes = {SolicitacoesBibliotecaRestController.class, RevisaoBibliotecaRestController.class})
@Configuration(proxyBeanMethods = false)
public class ProtecaoSolicitacoesBiblioteca extends RequestBodyAdviceAdapter implements WebMvcConfigurer {
    private static final JsonMapper LEITURA_JSON = JsonMapper.builder(JsonFactory.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(16).build())
            .build()).build();
    private final Semaphore vagas = new Semaphore(2);
    private final Map<Long, Janela> contas = new HashMap<>();
    private final Clock relogio;
    private final AcessoSolicitacoesBiblioteca acesso;
    private Janela global;
    private static final String RESERVA = ProtecaoSolicitacoesBiblioteca.class.getName();
    public ProtecaoSolicitacoesBiblioteca(Clock relogio, AcessoSolicitacoesBiblioteca acesso) {
        this.relogio = relogio; this.acesso = acesso;
    }
    @Override public boolean supports(MethodParameter p, Type t, Class<? extends HttpMessageConverter<?>> c) { return true; }
    @Override public HttpInputMessage beforeBodyRead(HttpInputMessage e, MethodParameter p, Type t,
            Class<? extends HttpMessageConverter<?>> c) throws IOException {
        HttpInputMessage limitado = CorpoHttpLimitado.ler(e, p.getParameterType() == PedidoBibliotecaRequest.class ? 786432 : 8192,
                "O pedido excede o tamanho permitido.");
        // O corpo já está limitado em memória; cada getBody() abre uma leitura independente.
        try (var parser = LEITURA_JSON.createParser(limitado.getBody())) {
            if (parser.nextToken() != JsonToken.START_OBJECT) throw jsonInvalido(limitado);
            parser.skipChildren();
            if (parser.nextToken() != null) throw jsonInvalido(limitado);
        } catch (JacksonException erro) {
            // Mensagens do parser podem conter nomes e conteúdo recebidos; não os propagar.
            throw jsonInvalido(limitado);
        }
        return limitado;
    }

    private HttpMessageNotReadableException jsonInvalido(HttpInputMessage entrada) {
        return new HttpMessageNotReadableException("Informe um único objeto JSON válido, sem campos repetidos.", entrada);
    }
    @Override public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
                if (!(handler instanceof HandlerMethod m) || m.getBeanType() != SolicitacoesBibliotecaRestController.class
                        || !m.getMethod().getName().equals("enviar")) return true;
                Long conta = acesso.conta(SecurityContextHolder.getContext().getAuthentication()).getId();
                reservar(conta);
                if (!vagas.tryAcquire()) throw new LimiteSolicitacaoBiblioteca("Há outros pedidos em preparação. Aguarde alguns segundos.");
                req.setAttribute(RESERVA, true);
                return true;
            }
            @Override public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object h, Exception e) {
                if (Boolean.TRUE.equals(req.getAttribute(RESERVA))) { req.removeAttribute(RESERVA); vagas.release(); }
            }
        });
    }
    private synchronized void reservar(Long conta) {
        Instant agora = relogio.instant();
        contas.entrySet().removeIf(e -> !e.getValue().fim().isAfter(agora));
        if (global == null || !global.fim().isAfter(agora)) global = new Janela(agora.plusSeconds(60), 0);
        Janela atual = contas.getOrDefault(conta, new Janela(agora.plusSeconds(60), 0));
        if (atual.total() >= 6 || global.total() >= 100 || (!contas.containsKey(conta) && contas.size() >= 1024))
            throw new LimiteSolicitacaoBiblioteca("Muitas tentativas de envio. Aguarde um minuto.");
        contas.put(conta, new Janela(atual.fim(), atual.total() + 1));
        global = new Janela(global.fim(), global.total() + 1);
    }
    private record Janela(Instant fim, int total) { }
}

package com.library.demo.usuario.web;

import java.util.concurrent.Semaphore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import com.library.demo.compartilhado.web.ContextoErroHttp;
import com.library.demo.usuario.web.controller.UsuarioRestController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Limita trabalho caro de cadastro por instância, sem filas nem bloqueio por IP compartilhado. */
@Component
public class LimiteCadastroPublico implements HandlerInterceptor {
    private static final String RESERVA = LimiteCadastroPublico.class.getName() + ".reserva";
    private final Semaphore vagas;

    public LimiteCadastroPublico(@Value("${biblioteca.cadastro.max-simultaneos:4}") int maximo) {
        if (maximo < 1 || maximo > 16) throw new IllegalArgumentException("Limite de cadastros deve estar entre 1 e 16.");
        vagas = new Semaphore(maximo);
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        // O handler já foi resolvido pelo MVC: URL codificada/context path não contornam a proteção.
        if (!(handler instanceof HandlerMethod metodo)
                || !UsuarioRestController.class.isAssignableFrom(metodo.getBeanType())
                || !metodo.getMethod().getName().equals("cadastrar")) return true;
        if (!vagas.tryAcquire()) {
            ContextoErroHttp.classificar(req, "CADASTRO_LIMITADO", null);
            res.setStatus(429);
            res.setHeader("Retry-After", "2");
            res.setContentType("application/json");
            res.setCharacterEncoding("UTF-8");
            res.getWriter().write("{\"codigo\":\"CADASTRO_LIMITADO\",\"mensagem\":\"Há outros cadastros em andamento. Aguarde alguns segundos e tente novamente.\"}");
            return false;
        }
        req.setAttribute(RESERVA, Boolean.TRUE);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception erro) {
        if (Boolean.TRUE.equals(req.getAttribute(RESERVA))) {
            req.removeAttribute(RESERVA);
            vagas.release();
        }
    }
}

package com.library.demo.engajamento.web;

import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import com.library.demo.engajamento.dominio.PaginaEngajamento;
import com.library.demo.reserva.web.controller.ReservaRestController;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Só páginas completas renderizadas e reservas próprias concluídas entram nas métricas. */
@Component
public class InterceptorEngajamento implements HandlerInterceptor {
    private static final String PAGINA = InterceptorEngajamento.class.getName() + ".pagina";
    private static final String CONTA = InterceptorEngajamento.class.getName() + ".conta";
    private final RegistroNavegacaoEngajamento registro;
    public InterceptorEngajamento(RegistroNavegacaoEngajamento registro) { this.registro = registro; }
    @Override public void postHandle(HttpServletRequest requisicao, HttpServletResponse resposta,
            Object handler, ModelAndView modelo) {
        if (modelo == null || !requisicao.getMethod().equals("GET") || modelo.getViewName() == null
                || requisicao.getDispatcherType() != DispatcherType.REQUEST) return;
        if (!registro.coletaHabilitada()) return;
        PaginaEngajamento.porTemplate(modelo.getViewName()).ifPresent(pagina -> {
            Long conta = registro.conta(requisicao);
            requisicao.setAttribute(PAGINA, pagina);
            requisicao.setAttribute(CONTA, conta);
            modelo.addObject("engajamentoPagina", pagina.codigo());
            modelo.addObject("engajamentoConta", conta);
        });
    }
    @Override public void afterCompletion(HttpServletRequest requisicao, HttpServletResponse resposta,
            Object handler, Exception erro) {
        if (erro != null || resposta.getStatus() < 200 || resposta.getStatus() >= 300) return;
        if (requisicao.getAttribute(PAGINA) instanceof PaginaEngajamento pagina) {
            registro.pagina(requisicao, pagina, (Long) requisicao.getAttribute(CONTA));
        }
        if (requisicao.getMethod().equals("POST") && handler instanceof HandlerMethod metodo
                && metodo.getBeanType() == ReservaRestController.class && metodo.getMethod().getName().equals("criar")) {
            registro.reserva(requisicao);
        }
    }
}

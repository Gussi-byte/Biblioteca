package com.library.demo.engajamento.web;

import java.io.IOException;
import java.lang.reflect.Type;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;
import com.library.demo.compartilhado.web.CorpoHttpLimitado;

/** O sinal tem um único código curto; limita a leitura a 1 KiB antes de converter o JSON. */
@ControllerAdvice(assignableTypes = AtividadeEngajamentoController.class)
public class LimiteCorpoAtividade extends RequestBodyAdviceAdapter {
    @Override public boolean supports(MethodParameter parametro, Type tipo,
            Class<? extends HttpMessageConverter<?>> conversor) { return true; }
    @Override public HttpInputMessage beforeBodyRead(HttpInputMessage entrada, MethodParameter parametro,
            Type tipo, Class<? extends HttpMessageConverter<?>> conversor) throws IOException {
        return CorpoHttpLimitado.ler(entrada, 1024, "Sinal de atividade acima do limite.");
    }
}

package com.library.demo.suporte.web;

import java.io.IOException;
import java.lang.reflect.Type;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;
import com.library.demo.compartilhado.web.CorpoHttpLimitado;

/** Limita também JSON chunked antes da desserialização, sem alterar outras APIs. */
@ControllerAdvice(assignableTypes = SuporteRestController.class)
public class LimiteCorpoSuporte extends RequestBodyAdviceAdapter {
    @Override
    public boolean supports(MethodParameter parametro, Type tipo,
            Class<? extends HttpMessageConverter<?>> conversor) { return true; }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage entrada, MethodParameter parametro,
            Type tipo, Class<? extends HttpMessageConverter<?>> conversor) throws IOException {
        return CorpoHttpLimitado.ler(entrada, 32768,
                "Mensagem de suporte acima do limite.");
    }
}

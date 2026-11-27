package com.library.demo.suporte.web;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

/** Limita também JSON chunked antes da desserialização, sem alterar outras APIs. */
@ControllerAdvice(assignableTypes = SuporteRestController.class)
public class LimiteCorpoSuporte extends RequestBodyAdviceAdapter {
    @Override
    public boolean supports(MethodParameter parametro, Type tipo,
            Class<? extends HttpMessageConverter<?>> conversor) { return true; }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage entrada, MethodParameter parametro,
            Type tipo, Class<? extends HttpMessageConverter<?>> conversor) throws IOException {
        byte[] dados = entrada.getBody().readNBytes(32769);
        if (dados.length > 32768) {
            throw new HttpMessageNotReadableException("Mensagem de suporte acima do limite.", entrada);
        }
        return new HttpInputMessage() {
            public HttpHeaders getHeaders() { return entrada.getHeaders(); }
            public InputStream getBody() { return new ByteArrayInputStream(dados); }
        };
    }
}

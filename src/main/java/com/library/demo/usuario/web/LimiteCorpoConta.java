package com.library.demo.usuario.web;

import java.io.IOException;
import java.lang.reflect.Type;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;
import com.library.demo.compartilhado.web.CorpoHttpLimitado;
import com.library.demo.usuario.web.controller.UsuarioRestController;

/** Recusa JSON excessivo de cadastro/perfil antes de criar objetos ou processar senhas. */
@ControllerAdvice(assignableTypes = UsuarioRestController.class)
public class LimiteCorpoConta extends RequestBodyAdviceAdapter {
    @Override
    public boolean supports(MethodParameter parametro, Type tipo,
            Class<? extends HttpMessageConverter<?>> conversor) { return true; }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage entrada, MethodParameter parametro,
            Type tipo, Class<? extends HttpMessageConverter<?>> conversor) throws IOException {
        return CorpoHttpLimitado.ler(entrada, 16_384, "Dados da conta acima do limite.");
    }
}

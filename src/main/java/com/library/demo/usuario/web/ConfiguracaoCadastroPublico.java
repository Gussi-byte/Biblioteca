package com.library.demo.usuario.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** A proteção pertence ao cadastro; páginas, login e outras APIs não consomem suas vagas. */
@Configuration
public class ConfiguracaoCadastroPublico implements WebMvcConfigurer {
    private final LimiteCadastroPublico limite;

    public ConfiguracaoCadastroPublico(LimiteCadastroPublico limite) { this.limite = limite; }

    @Override
    public void addInterceptors(InterceptorRegistry registro) { registro.addInterceptor(limite); }
}

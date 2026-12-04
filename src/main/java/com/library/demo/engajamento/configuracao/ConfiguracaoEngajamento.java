package com.library.demo.engajamento.configuracao;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import com.library.demo.engajamento.web.InterceptorEngajamento;

@Configuration
public class ConfiguracaoEngajamento implements WebMvcConfigurer {
    private final InterceptorEngajamento interceptor;
    public ConfiguracaoEngajamento(InterceptorEngajamento interceptor) { this.interceptor = interceptor; }
    @Override public void addInterceptors(InterceptorRegistry registro) { registro.addInterceptor(interceptor); }
}

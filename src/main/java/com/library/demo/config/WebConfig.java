package com.library.demo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Publica capas e imagens da marca em {@code /uploads/**} e mantém os arquivos
 * empacotados como fallback para instalações existentes.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final UploadProperties uploadProperties;

    public WebConfig(UploadProperties uploadProperties) {
        this.uploadProperties = uploadProperties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String diretorioExterno = uploadProperties.getDiretorio().toUri().toString();
        if (!diretorioExterno.endsWith("/"))
            diretorioExterno += "/";
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(
                        diretorioExterno,
                        "classpath:/static/uploads/");
    }
}

package com.library.demo.configuracao;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Publica capas e imagens da marca em {@code /uploads/**} e mantém os arquivos
 * empacotados como fallback para instalações existentes.
 */
@Configuration
public class ConfiguracaoWeb implements WebMvcConfigurer {

    private final PropriedadesUpload propriedadesUpload;

    public ConfiguracaoWeb(PropriedadesUpload propriedadesUpload) {
        this.propriedadesUpload = propriedadesUpload;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        String diretorioExterno = propriedadesUpload.getDiretorio().toUri().toString();
        if (!diretorioExterno.endsWith("/"))
            diretorioExterno += "/";
        registro.addResourceHandler("/uploads/**")
                .addResourceLocations(
                        diretorioExterno,
                        "classpath:/static/uploads/");
    }
}

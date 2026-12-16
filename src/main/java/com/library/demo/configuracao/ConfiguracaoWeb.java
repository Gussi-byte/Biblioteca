package com.library.demo.configuracao;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/** Capas e marcas herdam a autorização institucional, inclusive no fallback legado. */
@Configuration
public class ConfiguracaoWeb implements WebMvcConfigurer {
    private final PropriedadesUpload propriedadesUpload;
    private final AcessoUpload acessoUpload;

    public ConfiguracaoWeb(PropriedadesUpload propriedadesUpload, AcessoUpload acessoUpload) {
        this.propriedadesUpload = propriedadesUpload; this.acessoUpload = acessoUpload;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        String diretorioExterno = propriedadesUpload.getDiretorio().toUri().toString();
        if (!diretorioExterno.endsWith("/")) diretorioExterno += "/";
        registro.addResourceHandler("/uploads/**")
                .addResourceLocations(diretorioExterno, "classpath:/static/uploads/")
                .setCacheControl(CacheControl.noStore())
                .resourceChain(false)
                .addResolver(new ResolutorUploadProtegido(acessoUpload, propriedadesUpload.getDiretorio()))
                .addResolver(new PathResourceResolver());
    }
}

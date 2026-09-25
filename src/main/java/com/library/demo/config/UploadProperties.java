package com.library.demo.config;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Configuração tipada e normalizada do diretório externo de capas. */
@Component
@ConfigurationProperties(prefix = "biblioteca.upload")
public class UploadProperties {

    private Path diretorio = Path.of("uploads");

    public Path getDiretorio() {
        return diretorio.toAbsolutePath().normalize();
    }

    public void setDiretorio(Path diretorio) {
        if (diretorio == null)
            throw new IllegalArgumentException("O diretório de uploads é obrigatório.");
        this.diretorio = diretorio;
    }
}

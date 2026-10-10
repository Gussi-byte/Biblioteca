package com.library.demo.configuracao;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Configuração tipada do diretório externo de capas e imagens da marca. */
@Component
@ConfigurationProperties(prefix = "biblioteca.upload")
public class PropriedadesUpload {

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

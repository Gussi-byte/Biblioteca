package com.library.demo.biblioteca.configuracao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import com.library.demo.biblioteca.dominio.Biblioteca;

/** Define a instituição usada enquanto a seleção multibiblioteca é incremental. */
@Component
@ConfigurationProperties(prefix = "biblioteca.contexto")
public class PropriedadesContextoBiblioteca {

    private String slugPadrao = Biblioteca.SLUG_PADRAO;

    public String getSlugPadrao() {
        return slugPadrao;
    }

    public void setSlugPadrao(String slugPadrao) {
        if (slugPadrao == null
                || !slugPadrao.matches("[a-z0-9]+(?:-[a-z0-9]+)*")) {
            throw new IllegalArgumentException(
                    "O slug padrão da biblioteca deve usar letras minúsculas, números e hífens.");
        }
        if (slugPadrao.length() > 100) {
            throw new IllegalArgumentException(
                    "O slug padrão da biblioteca deve possuir no máximo 100 caracteres.");
        }

        this.slugPadrao = slugPadrao;
    }
}

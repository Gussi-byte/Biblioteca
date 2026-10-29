package com.library.demo.configuracao;

import java.security.SecureRandom;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/** Configuracao do cookie persistente opcional do login local. */
@Component
@ConfigurationProperties(prefix = "biblioteca.seguranca.remember-me")
public class PropriedadesRememberMe {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(PropriedadesRememberMe.class);

    private String chave;
    private int validadeDias = 14;
    private boolean cookieSeguro;

    @PostConstruct
    void prepararChave() {
        if (chave != null && !chave.isBlank()) {
            chave = chave.trim();
            if (chave.length() < 32) {
                throw new IllegalArgumentException(
                        "REMEMBER_ME_KEY deve possuir pelo menos 32 caracteres.");
            }
            return;
        }

        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        chave = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        LOGGER.warn("REMEMBER_ME_KEY nao configurada; foi criada uma chave "
                + "temporaria. Logins lembrados expirarao ao reiniciar a aplicacao.");
    }

    public String getChave() {
        return chave;
    }

    public void setChave(String chave) {
        this.chave = chave;
    }

    public int getValidadeDias() {
        return validadeDias;
    }

    public void setValidadeDias(int validadeDias) {
        if (validadeDias < 1 || validadeDias > 30) {
            throw new IllegalArgumentException(
                    "A validade do Remember-Me deve estar entre 1 e 30 dias.");
        }
        this.validadeDias = validadeDias;
    }

    public boolean isCookieSeguro() {
        return cookieSeguro;
    }

    public void setCookieSeguro(boolean cookieSeguro) {
        this.cookieSeguro = cookieSeguro;
    }
}

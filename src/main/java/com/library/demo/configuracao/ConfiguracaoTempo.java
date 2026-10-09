package com.library.demo.configuracao;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Fornece um relógio único, permitindo testar regras dependentes de data. */
@Configuration
public class ConfiguracaoTempo {

    @Bean
    public Clock relogioAplicacao() {
        return Clock.systemDefaultZone();
    }
}

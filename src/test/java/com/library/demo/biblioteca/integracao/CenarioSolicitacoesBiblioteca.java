package com.library.demo.biblioteca.integracao;

import java.lang.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistrar;
import com.library.demo.suporte.BancoPostgresTeste;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(classes = com.library.demo.AplicacaoBiblioteca.class, properties = {
    "spring.config.import=", "spring.datasource.url=jdbc:h2:mem:criacao_funcional;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.datasource.hikari.maximum-pool-size=4", "spring.datasource.hikari.minimum-idle=0",
    "spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.show-sql=false",
    "logging.level.root=WARN", "spring.main.banner-mode=off", "debug=false",
    "PORTAL_ADMIN_IDS=950001", "biblioteca.suporte.habilitado=false", "biblioteca.engajamento.habilitado=false",
    "REMEMBER_ME_KEY=chave-sintetica-apenas-dos-testes-de-criacao",
    "spring.security.oauth2.client.registration.google.client-id=test-client-id",
    "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@Import(CenarioSolicitacoesBiblioteca.Banco.class)
@interface CenarioSolicitacoesBiblioteca {
    @TestConfiguration(proxyBeanMethods = false)
    class Banco {
        @Bean DynamicPropertyRegistrar postgresSintetico() {
            return BancoPostgresTeste::configurarSeInformado;
        }
    }
}

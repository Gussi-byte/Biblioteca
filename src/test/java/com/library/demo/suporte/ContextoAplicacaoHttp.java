package com.library.demo.suporte;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.scheduling.config.TaskManagementConfigUtils;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;

import com.library.demo.AplicacaoBiblioteca;

/** Um contexto real compartilhado pelos fluxos; cada cenário mantém sua própria transação. */
@AutoConfigureMockMvc
@SpringBootTest(classes = AplicacaoBiblioteca.class, properties = {
                "spring.datasource.url=jdbc:h2:mem:biblioteca_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.config.import=",
                "spring.datasource.hikari.maximum-pool-size=2",
                "spring.datasource.hikari.minimum-idle=0",
                "biblioteca.suporte.habilitado=false",
                "biblioteca.engajamento.habilitado=false",
                "REMEMBER_ME_KEY=chave-sintetica-apenas-dos-testes-de-fluxo",
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.jpa.show-sql=false",
                "debug=false",
                "logging.level.root=WARN",
                "logging.level.org.hibernate.SQL=OFF",
                "spring.main.banner-mode=off",
                "spring.task.scheduling.enabled=false",
                "spring.security.oauth2.client.registration.google.client-id=test-client-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@Import(ContextoAplicacaoHttp.SemAgendamento.class)
public abstract class ContextoAplicacaoHttp {

    @Autowired
    protected MockMvc mvc;

    protected static MockHttpSession sessaoComPapel(
                    String identidade,
                    String papel) {
            var contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                            identidade,
                            "senha",
                            List.of(new SimpleGrantedAuthority(papel))));
            var sessao = new MockHttpSession();
            sessao.setAttribute(
                            HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                            contexto);
            return sessao;
    }

    /** Evita jobs periódicos concorrentes, sem substituir os serviços chamados explicitamente. */
    @TestConfiguration(proxyBeanMethods = false)
    public static class SemAgendamento {
        @Bean
        static BeanFactoryPostProcessor desativarTarefasPeriodicas() {
            return fabrica -> {
                if (fabrica instanceof BeanDefinitionRegistry registro) {
                    String nome = TaskManagementConfigUtils.SCHEDULED_ANNOTATION_PROCESSOR_BEAN_NAME;
                    if (registro.containsBeanDefinition(nome)) registro.removeBeanDefinition(nome);
                }
            };
        }
    }
}

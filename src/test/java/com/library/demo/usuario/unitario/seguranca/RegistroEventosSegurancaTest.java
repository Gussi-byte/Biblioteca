package com.library.demo.usuario.unitario.seguranca;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;

import com.library.demo.configuracao.PropriedadesRememberMe;
import com.library.demo.usuario.seguranca.RegistroEventosSeguranca;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

/** Confere se eventos de segurança omitem e-mail e endereço de origem. */
class RegistroEventosSegurancaTest {

    @Test
    void eventoNaoDeveExporEmailOuEnderecoDeOrigem() {
        PropriedadesRememberMe propriedades = new PropriedadesRememberMe();
        propriedades.setChave("chave-de-auditoria-com-mais-de-32-caracteres");
        RegistroEventosSeguranca registro = new RegistroEventosSeguranca(propriedades);
        MockHttpServletRequest requisicao = new MockHttpServletRequest();
        requisicao.setRemoteAddr("192.0.2.25");

        Logger logger = (Logger) LoggerFactory.getLogger("SEGURANCA_AUDITORIA");
        Level nivelAnterior = logger.getLevel();
        ListAppender<ILoggingEvent> coletor = new ListAppender<>();
        coletor.start();
        logger.setLevel(Level.INFO);
        logger.addAppender(coletor);
        try {
            registro.loginFalhou(requisicao, "pessoa@biblioteca.test");
        } finally {
            logger.detachAppender(coletor);
            logger.setLevel(nivelAnterior);
            coletor.stop();
        }

        String mensagem = coletor.list.getFirst().getFormattedMessage();
        assertTrue(mensagem.contains("evento=AUTH_FAILURE"));
        assertTrue(mensagem.contains("identidade="));
        assertTrue(mensagem.contains("origem="));
        assertFalse(mensagem.contains("pessoa@biblioteca.test"));
        assertFalse(mensagem.contains("192.0.2.25"));
    }
}

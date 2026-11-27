package com.library.demo.suporte.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Properties;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import com.library.demo.suporte.aplicacao.*;
import com.library.demo.suporte.aplicacao.dto.SuporteRequest;
import com.library.demo.suporte.configuracao.PropriedadesSuporte;
import com.library.demo.suporte.infraestrutura.EmailSmtpSuporte;

/** Confere destinatário fixo, texto simples e remoção dos detalhes internos nas falhas. */
class EmailSmtpSuporteTest {
    private PropriedadesSuporte propriedades() {
        var p = new PropriedadesSuporte();
        p.setHabilitado(true);
        p.setRemetente("portal@example.test");
        p.setDestinatario("equipe@example.test");
        return p;
    }

    private EmailSmtpSuporte adapter(JavaMailSender email, PropriedadesSuporte p) {
        var beans = new StaticListableBeanFactory();
        beans.addBean("mailSender", email);
        return new EmailSmtpSuporte(beans.getBeanProvider(JavaMailSender.class), p, "smtp.example.test");
    }

    @Test
    void enviaSomenteParaEquipeComRespostaAoContatoInformado() throws Exception {
        var email = mock(JavaMailSender.class);
        var mensagem = new MimeMessage(Session.getInstance(new Properties()));
        when(email.createMimeMessage()).thenReturn(mensagem);
        var dados = new SuporteRequest("Pessoa", "pessoa@example.test", "", "PROBLEMA",
                "<script>alert(1)</script> é o texto informado na mensagem.");
        adapter(email, propriedades()).enviar(dados, "protocolo-fixture");
        assertEquals("equipe@example.test", mensagem.getAllRecipients()[0].toString());
        assertEquals("portal@example.test", mensagem.getFrom()[0].toString());
        assertEquals("pessoa@example.test", mensagem.getReplyTo()[0].toString());
        assertTrue(mensagem.getContent().toString().contains(dados.mensagem()));
        assertFalse(mensagem.isMimeType("text/html"));
        verify(email).send(mensagem);
    }

    @Test
    void falhaSmtpNaoExibeSenhaHostOuCausa() throws Exception {
        var email = mock(JavaMailSender.class);
        when(email.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        doThrow(new MailSendException("smtp-interno password=segredo-sintetico")).when(email).send(any(MimeMessage.class));
        var falha = assertThrows(CanalSuporteIndisponivel.class, () ->
                adapter(email, propriedades()).enviar(new SuporteRequest("Pessoa", "pessoa@example.test",
                        "", "DUVIDA", "Mensagem válida para testar a falha."), "teste"));
        assertNull(falha.getCause());
        assertFalse(falha.getMessage().contains("segredo"));
        assertFalse(falha.getMessage().contains("smtp-interno"));
    }

    @Test
    void destinoMultiploOuHostAusenteMantemCanalDesabilitado() {
        var email = mock(JavaMailSender.class);
        var p = propriedades();
        p.setDestinatario("um@example.test,dois@example.test");
        assertFalse(adapter(email, p).disponivel());
        var beans = new StaticListableBeanFactory();
        beans.addBean("mailSender", email);
        assertFalse(new EmailSmtpSuporte(beans.getBeanProvider(JavaMailSender.class), propriedades(), "").disponivel());
    }
}

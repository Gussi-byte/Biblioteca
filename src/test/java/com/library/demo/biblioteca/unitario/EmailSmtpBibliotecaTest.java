package com.library.demo.biblioteca.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Properties;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import com.library.demo.biblioteca.infraestrutura.EmailSmtpBiblioteca;
import com.library.demo.suporte.configuracao.PropriedadesSuporte;

class EmailSmtpBibliotecaTest {
    @SuppressWarnings("unchecked")
    private ObjectProvider<JavaMailSender> provedor(JavaMailSender sender) {
        var provider = (ObjectProvider<JavaMailSender>) mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        return provider;
    }
    private PropriedadesSuporte configuracao() {
        var regras = new PropriedadesSuporte();
        regras.setHabilitado(true);
        regras.setRemetente("suporte@biblioteca.test");
        regras.setDestinatario("equipe@biblioteca.test");
        return regras;
    }
    @Test void emailUsaAlternativasTextoEHtmlERemetenteDoSuporteSemConexaoReal() throws Exception {
        var sender = mock(JavaMailSender.class);
        var mensagem = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(mensagem);
        var canal = new EmailSmtpBiblioteca(provedor(sender), configuracao(), "smtp.biblioteca.test");
        canal.enviar("conta@biblioteca.test", "Resultado sintético", "Nome: <b>literal</b>", "<p>Nome: &lt;b&gt;literal&lt;/b&gt;</p>");
        mensagem.saveChanges();
        verify(sender).send(mensagem);
        assertEquals("suporte@biblioteca.test", mensagem.getFrom()[0].toString());
        assertEquals("conta@biblioteca.test", mensagem.getAllRecipients()[0].toString());
        assertTrue(mensagem.isMimeType("multipart/*"));
        assertEquals("Nome: <b>literal</b>", conteudo(mensagem, "text/plain"));
        assertEquals("<p>Nome: &lt;b&gt;literal&lt;/b&gt;</p>", conteudo(mensagem, "text/html"));
    }
    @Test void destinoComCabecalhoInjetadoEhRecusadoAntesDoEnvio() {
        var sender = mock(JavaMailSender.class);
        var canal = new EmailSmtpBiblioteca(provedor(sender), configuracao(), "smtp.biblioteca.test");
        assertThrows(IllegalStateException.class,
                () -> canal.enviar("conta@biblioteca.test\r\nBcc: outra@biblioteca.test", "Assunto", "Texto", "<p>Texto</p>"));
        verifyNoInteractions(sender);
    }
    private String conteudo(jakarta.mail.Part parte, String tipo) throws Exception {
        if (parte.isMimeType(tipo)) return (String) parte.getContent();
        if (parte.isMimeType("multipart/*")) {
            var partes = (jakarta.mail.Multipart) parte.getContent();
            for (int i = 0; i < partes.getCount(); i++) {
                String encontrado = conteudo(partes.getBodyPart(i), tipo);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }
}

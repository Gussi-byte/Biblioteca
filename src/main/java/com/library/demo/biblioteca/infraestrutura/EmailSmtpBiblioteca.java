package com.library.demo.biblioteca.infraestrutura;

import java.nio.charset.StandardCharsets;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import com.library.demo.biblioteca.aplicacao.EnvioAvisoBiblioteca;
import com.library.demo.suporte.configuracao.PropriedadesSuporte;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/** Reutiliza SMTP e remetente do suporte; destino vem apenas da configuração ou da conta persistida. */
@Component
public class EmailSmtpBiblioteca implements EnvioAvisoBiblioteca {
    private final ObjectProvider<JavaMailSender> remetentes;
    private final PropriedadesSuporte suporte;
    private final String host;
    public EmailSmtpBiblioteca(ObjectProvider<JavaMailSender> remetentes, PropriedadesSuporte suporte,
            @Value("${spring.mail.host:}") String host) {
        this.remetentes = remetentes; this.suporte = suporte; this.host = host;
    }
    public String enderecoSuporte() { return suporte.getDestinatario(); }
    public boolean disponivel() {
        return suporte.isHabilitado() && !host.isBlank() && remetentes.getIfAvailable() != null
                && enderecoValido(suporte.getRemetente()) && enderecoValido(suporte.getDestinatario());
    }
    public void enviar(String destinatario, String assunto, String texto, String html) {
        JavaMailSender remetente = remetentes.getIfAvailable();
        if (!disponivel() || remetente == null || !enderecoValido(destinatario))
            throw new IllegalStateException("Canal de aviso indisponível.");
        try {
            var mensagem = remetente.createMimeMessage();
            var email = new MimeMessageHelper(mensagem, true, StandardCharsets.UTF_8.name());
            email.setFrom(suporte.getRemetente());
            email.setTo(destinatario);
            email.setSubject("[Pórtico] " + assunto);
            email.setText(texto, html);
            remetente.send(mensagem);
        } catch (MessagingException | MailException falha) {
            throw new IllegalStateException("Não foi possível confirmar o aviso por e-mail.");
        }
    }
    private boolean enderecoValido(String valor) {
        if (valor == null || valor.isBlank() || valor.contains("\r") || valor.contains("\n")) return false;
        try {
            var enderecos = InternetAddress.parse(valor, true);
            if (enderecos.length != 1 || enderecos[0].getPersonal() != null) return false;
            enderecos[0].validate();
            return true;
        } catch (MessagingException erro) { return false; }
    }
}

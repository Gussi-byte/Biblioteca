package com.library.demo.suporte.infraestrutura;

import java.nio.charset.StandardCharsets;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import com.library.demo.suporte.aplicacao.CanalSuporteIndisponivel;
import com.library.demo.suporte.aplicacao.EnvioEmailSuporte;
import com.library.demo.suporte.aplicacao.dto.SuporteRequest;
import com.library.demo.suporte.configuracao.PropriedadesSuporte;

/** Envia texto simples a um destinatário fixo. O visitante nunca escolhe o destino. */
@Component
public class EmailSmtpSuporte implements EnvioEmailSuporte {
    private final ObjectProvider<JavaMailSender> remetentes;
    private final PropriedadesSuporte propriedades;
    private final String host;

    public EmailSmtpSuporte(ObjectProvider<JavaMailSender> remetentes, PropriedadesSuporte propriedades,
            @Value("${spring.mail.host:}") String host) {
        this.remetentes = remetentes;
        this.propriedades = propriedades;
        this.host = host;
    }

    @Override
    public boolean disponivel() {
        return propriedades.isHabilitado() && !host.isBlank() && remetentes.getIfAvailable() != null
                && enderecoValido(propriedades.getRemetente())
                && enderecoValido(propriedades.getDestinatario());
    }

    @Override
    public void enviar(SuporteRequest dados, String protocolo) {
        JavaMailSender remetente = remetentes.getIfAvailable();
        if (!disponivel() || remetente == null) throw new CanalSuporteIndisponivel();
        try {
            var mensagem = remetente.createMimeMessage();
            var email = new MimeMessageHelper(mensagem, StandardCharsets.UTF_8.name());
            email.setFrom(propriedades.getRemetente());
            email.setTo(propriedades.getDestinatario());
            email.setReplyTo(dados.email());
            email.setSubject("[Portal de Bibliotecas] " + dados.assunto() + " | " + protocolo);
            email.setText("""
                    Nova mensagem de suporte
                    Protocolo: %s
                    Assunto: %s
                    Nome informado: %s
                    E-mail informado: %s
                    Telefone: %s

                    Mensagem:
                    %s

                    Contato informado pelo visitante, sem verificação de titularidade.
                    """.formatted(protocolo, dados.assunto(), dados.nome(), dados.email(),
                    dados.telefone().isBlank() ? "Não informado" : dados.telefone(), dados.mensagem()), false);
            remetente.send(mensagem);
        } catch (MessagingException | MailException falha) {
            // A exceção original pode conter dados SMTP; não a encadear nem registrar.
            throw new CanalSuporteIndisponivel();
        }
    }

    private boolean enderecoValido(String endereco) {
        if (endereco == null || endereco.isBlank() || endereco.contains("\r") || endereco.contains("\n")) return false;
        try {
            InternetAddress[] enderecos = InternetAddress.parse(endereco, true);
            if (enderecos.length != 1 || enderecos[0].getPersonal() != null) return false;
            enderecos[0].validate();
            return true;
        } catch (MessagingException invalido) {
            return false;
        }
    }
}

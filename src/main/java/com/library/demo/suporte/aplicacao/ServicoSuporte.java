package com.library.demo.suporte.aplicacao;

import java.util.UUID;
import java.util.concurrent.Semaphore;
import org.springframework.stereotype.Service;
import com.library.demo.suporte.aplicacao.dto.SuporteRequest;
import com.library.demo.usuario.dominio.RegrasUsuario;

/** Valida o contato e confirma o recebimento apenas após a aceitação pelo SMTP. */
@Service
public class ServicoSuporte {
    private final EnvioEmailSuporte emails;
    private final ProtecaoEnvioSuporte protecao;
    private final Semaphore envios = new Semaphore(2);

    public ServicoSuporte(EnvioEmailSuporte emails, ProtecaoEnvioSuporte protecao) {
        this.emails = emails;
        this.protecao = protecao;
    }

    public boolean disponivel() { return emails.disponivel(); }

    public String enviar(SuporteRequest dados, String origem) {
        if (!RegrasUsuario.telefoneValido(dados.telefone())) {
            throw new IllegalArgumentException("Informe um telefone válido com DDD ou deixe o campo vazio.");
        }
        if (!disponivel()) throw new CanalSuporteIndisponivel();
        protecao.reservar(origem);
        if (!envios.tryAcquire()) throw new LimiteEnvioSuporte(30);
        try {
            String protocolo = UUID.randomUUID().toString();
            emails.enviar(dados, protocolo);
            return protocolo;
        } finally {
            envios.release();
        }
    }
}

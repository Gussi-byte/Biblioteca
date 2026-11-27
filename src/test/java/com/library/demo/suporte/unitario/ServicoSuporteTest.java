package com.library.demo.suporte.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.Clock;
import com.library.demo.suporte.aplicacao.*;
import com.library.demo.suporte.aplicacao.dto.SuporteRequest;
import org.junit.jupiter.api.Test;

/** Confere aceitação, indisponibilidade e recusa antes de chamar o transporte. */
class ServicoSuporteTest {
    private SuporteRequest dados(String telefone) {
        return new SuporteRequest("Pessoa de teste", "pessoa@example.test", telefone, "DUVIDA",
                "Preciso de ajuda para encontrar minha biblioteca.");
    }

    @Test
    void confirmaSomenteDepoisDeEnviarSemAlterarConta() {
        var email = mock(EnvioEmailSuporte.class);
        when(email.disponivel()).thenReturn(true);
        var servico = new ServicoSuporte(email, new ProtecaoEnvioSuporte(Clock.systemUTC()));
        String protocolo = servico.enviar(dados(""), "origem-teste");
        assertDoesNotThrow(() -> java.util.UUID.fromString(protocolo));
        verify(email).enviar(dados(""), protocolo);
    }

    @Test
    void falhaDoProvedorNaoViraSucesso() {
        var email = mock(EnvioEmailSuporte.class);
        when(email.disponivel()).thenReturn(true);
        doThrow(new CanalSuporteIndisponivel()).when(email).enviar(any(), anyString());
        var servico = new ServicoSuporte(email, new ProtecaoEnvioSuporte(Clock.systemUTC()));
        assertThrows(CanalSuporteIndisponivel.class, () -> servico.enviar(dados(""), "origem-teste"));
    }

    @Test
    void semConfiguracaoNaoTentaEnviar() {
        var email = mock(EnvioEmailSuporte.class);
        var servico = new ServicoSuporte(email, new ProtecaoEnvioSuporte(Clock.systemUTC()));
        assertThrows(CanalSuporteIndisponivel.class, () -> servico.enviar(dados(""), "origem-teste"));
        verify(email, never()).enviar(any(), anyString());
    }

    @Test
    void telefoneInvalidoNaoChegaAoProvedor() {
        var email = mock(EnvioEmailSuporte.class);
        var servico = new ServicoSuporte(email, new ProtecaoEnvioSuporte(Clock.systemUTC()));
        assertThrows(IllegalArgumentException.class, () -> servico.enviar(dados("123"), "origem-teste"));
        verifyNoInteractions(email);
    }

    @Test
    void representacaoDeDiagnosticoNaoExpoeDadosDoContato() {
        var contato = dados("(64) 99999-9999");
        assertEquals("SuporteRequest[conteudo=omitido]", contato.toString(),
                "O diagnóstico do framework não deve imprimir nome, contato ou mensagem.");
    }
}

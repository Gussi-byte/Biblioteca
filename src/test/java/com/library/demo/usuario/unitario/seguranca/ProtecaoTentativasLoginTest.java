package com.library.demo.usuario.unitario.seguranca;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.library.demo.configuracao.PropriedadesProtecaoLogin;
import com.library.demo.usuario.seguranca.ProtecaoTentativasLogin;

/**
 * Confere o bloqueio temporário de tentativas de login com relógio controlado.
 */
class ProtecaoTentativasLoginTest {

    @Test
    void bloqueioDeveExpirarSemSerProrrogadoPorConsultas() {
        PropriedadesProtecaoLogin propriedades = new PropriedadesProtecaoLogin();
        propriedades.setMaxFalhasContaOrigem(3);
        propriedades.setMaxFalhasOrigem(10);
        propriedades.setJanela(Duration.ofMinutes(15));
        propriedades.setBloqueio(Duration.ofMinutes(1));
        RelogioMutavel relogio = new RelogioMutavel(
                Instant.parse("2026-10-29T12:00:00Z"));
        ProtecaoTentativasLogin protecao = new ProtecaoTentativasLogin(propriedades, relogio);

        assertFalse(protecao.registrarFalha("leitor@test", "127.0.0.1")
                .bloqueada());
        assertFalse(protecao.registrarFalha("leitor@test", "127.0.0.1")
                .bloqueada());
        assertTrue(protecao.registrarFalha("leitor@test", "127.0.0.1")
                .bloqueada());
        assertTrue(protecao.verificar("leitor@test", "127.0.0.1")
                .bloqueada());

        relogio.avancar(Duration.ofSeconds(61));

        assertFalse(protecao.verificar("leitor@test", "127.0.0.1")
                .bloqueada());
        protecao.registrarSucesso("leitor@test", "127.0.0.1");
        assertFalse(protecao.registrarFalha("leitor@test", "127.0.0.1")
                .bloqueada());
    }

    private static final class RelogioMutavel extends Clock {
        private Instant instante;

        private RelogioMutavel(Instant instante) {
            this.instante = instante;
        }

        void avancar(Duration duracao) {
            instante = instante.plus(duracao);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return instante;
        }
    }
}

package com.library.demo.notificacao.integracao;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.notificacao.aplicacao.dto.NotificacaoResponse;
import com.library.demo.suporte.BancoPostgresTeste;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;

/** Exercita commits, rollback e titularidade com persistência real e dados descartáveis. */
@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:caixa_notificacao;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.hikari.maximum-pool-size=2", "spring.datasource.hikari.minimum-idle=0",
        "spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.show-sql=false",
        "biblioteca.logs.persistir=false", "biblioteca.engajamento.habilitado=false",
        "biblioteca.suporte.habilitado=false", "logging.level.root=WARN", "debug=false",
        "biblioteca.reserva.verificacao-expiracao-ms=3600000",
        "biblioteca.notificacao.verificacao-lembretes-ms=3600000",
        "spring.main.banner-mode=off", "REMEMBER_ME_KEY=chave-sintetica-caixa-notificacoes",
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@Import(CaixaNotificacaoIntegrationTest.RelogioTeste.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CaixaNotificacaoIntegrationTest {
    private static final Instant INSTANTE = Instant.parse("2026-12-12T12:00:00Z");
    private static final LocalDateTime AGORA = LocalDateTime.ofInstant(INSTANTE, ZoneOffset.UTC);
    @Autowired EntityManager entidades;
    @Autowired ServicoNotificacao notificacoes;
    @Autowired PlatformTransactionManager transacoes;
    @Autowired JdbcTemplate jdbc;
    private Usuario destinatario;
    private Usuario outro;

    @DynamicPropertySource
    static void postgresDescartavel(DynamicPropertyRegistry propriedades) {
        BancoPostgresTeste.configurarSeInformado(propriedades);
    }

    @BeforeEach
    void prepararContasCommitadas() {
        new TransactionTemplate(transacoes).executeWithoutResult(status -> {
            destinatario = usuario();
            outro = usuario();
        });
    }

    @Test
    void listaTemVinteMensagensDaContaEContadorPreservaTotalNaoLido() {
        criarMensagens(25, 3);
        var pagina = notificacoes.listarDoUsuario(destinatario.getId());
        assertEquals(20, pagina.size());
        var ids = new HashSet<>(jdbc.queryForList("select id from notificacoes where usuario_id = ?", Long.class, destinatario.getId()));
        assertTrue(pagina.stream().allMatch(item -> ids.contains(item.id())));
        assertEquals(25, notificacoes.contarNaoLidas(destinatario.getId()));
        assertEquals(3, notificacoes.contarNaoLidas(outro.getId()));
    }

    @Test
    void titularidadeProtegeLeituraEExclusaoELeituraRepetidaMantemPrimeiroInstante() {
        var mensagem = aviso(destinatario, "Mensagem da conta");
        assertThrows(IllegalArgumentException.class, () -> notificacoes.marcarComoLida(mensagem.id(), outro.getId()));
        assertThrows(IllegalArgumentException.class, () -> notificacoes.excluirDoUsuario(mensagem.id(), outro.getId()));
        assertEquals(1, notificacoes.contarNaoLidas(destinatario.getId()));
        assertTrue(notificacoes.marcarComoLida(mensagem.id(), destinatario.getId()).lida());
        var primeiraLeitura = AGORA.minusHours(1);
        jdbc.update("update notificacoes set lida_em = ? where id = ?", Timestamp.valueOf(primeiraLeitura), mensagem.id());
        assertEquals(primeiraLeitura, notificacoes.marcarComoLida(mensagem.id(), destinatario.getId()).lidaEm());
        notificacoes.excluirDoUsuario(mensagem.id(), destinatario.getId());
        assertEquals(0, quantidade(destinatario));
    }

    @Test
    void leituraColetivaUsaMesmoInstanteESomenteATitularidadeInformada() {
        criarMensagens(25, 3);
        assertEquals(25, notificacoes.marcarTodasComoLidas(destinatario.getId()));
        assertEquals(0, notificacoes.marcarTodasComoLidas(destinatario.getId()));
        assertEquals(0, notificacoes.contarNaoLidas(destinatario.getId()));
        assertEquals(3, notificacoes.contarNaoLidas(outro.getId()));
        assertEquals(1L, Objects.requireNonNull(jdbc.queryForObject(
                "select count(distinct lida_em) from notificacoes where usuario_id = ?", Long.class, destinatario.getId())));
        assertEquals(AGORA, jdbc.queryForObject("select max(lida_em) from notificacoes where usuario_id = ?",
                LocalDateTime.class, destinatario.getId()));
    }

    @Test
    void exclusaoDaCaixaNaoAlcancaOutraConta() {
        criarMensagens(2, 3);
        notificacoes.excluirTodasDoUsuario(destinatario.getId());
        assertEquals(0, quantidade(destinatario));
        assertEquals(3, quantidade(outro));
    }

    @Test
    void notificacaoParticipaDaTransacaoExternaERollbackNaoDeixaRegistro() {
        long antes = quantidade(destinatario);
        assertThrows(FalhaSintetica.class, () -> new TransactionTemplate(transacoes).executeWithoutResult(status -> {
            assertNotNull(notificacoes.notificarAvisoAdministrativo(destinatario, outro, "Mensagem a reverter").id());
            throw new FalhaSintetica();
        }));
        assertEquals(antes, quantidade(destinatario));
    }

    private void criarMensagens(int quantidade, int externas) {
        new TransactionTemplate(transacoes).executeWithoutResult(status -> {
            for (int i = 0; i < quantidade; i++) notificacoes.notificarAvisoAdministrativo(destinatario, outro, "Mensagem " + i);
            for (int i = 0; i < externas; i++) notificacoes.notificarAvisoAdministrativo(outro, destinatario, "Outra conta " + i);
        });
    }

    private NotificacaoResponse aviso(Usuario usuario, String texto) {
        return notificacoes.notificarAvisoAdministrativo(usuario, outro, texto);
    }

    private long quantidade(Usuario usuario) {
        return Objects.requireNonNull(jdbc.queryForObject("select count(*) from notificacoes where usuario_id = ?", Long.class, usuario.getId()));
    }

    private Usuario usuario() {
        var usuario = new Usuario();
        usuario.setNomeUsuario("Conta sintética " + UUID.randomUUID());
        usuario.setEmail(UUID.randomUUID() + "@biblioteca.test");
        usuario.setSenha("hash-sintetico-sem-login-real");
        usuario.setPerfil(PerfilUsuario.LEITOR);
        entidades.persist(usuario);
        return usuario;
    }

    private static final class FalhaSintetica extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class RelogioTeste {
        @Bean @Primary Clock relogioCaixaNotificacao() {
            return Clock.fixed(INSTANTE, ZoneOffset.UTC);
        }
    }
}

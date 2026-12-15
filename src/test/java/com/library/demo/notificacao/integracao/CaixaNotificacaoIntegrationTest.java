package com.library.demo.notificacao.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Objects;
import java.util.UUID;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.hibernate.SessionFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import java.util.List;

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
import com.library.demo.notificacao.dominio.Notificacao;
import com.library.demo.notificacao.persistencia.RepositorioNotificacao;
import com.library.demo.suporte.ContadorConsultasSql;
import com.library.demo.suporte.ContextoAplicacaoHttp;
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
        "spring.datasource.hikari.maximum-pool-size=4", "spring.datasource.hikari.minimum-idle=0",
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.library.demo.suporte.ContadorConsultasSql",
        "biblioteca.logs.persistir=false", "biblioteca.engajamento.habilitado=false",
        "biblioteca.suporte.habilitado=false", "logging.level.root=WARN", "debug=false",
        "biblioteca.reserva.verificacao-expiracao-ms=3600000",
        "biblioteca.notificacao.verificacao-lembretes-ms=3600000",
        "spring.main.banner-mode=off", "REMEMBER_ME_KEY=chave-sintetica-caixa-notificacoes",
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@AutoConfigureMockMvc
@Import({CaixaNotificacaoIntegrationTest.RelogioTeste.class, ContextoAplicacaoHttp.SemAgendamento.class})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CaixaNotificacaoIntegrationTest {
    private static final Instant INSTANTE = Instant.parse("2026-12-12T12:00:00Z");
    private static final LocalDateTime AGORA = LocalDateTime.ofInstant(INSTANTE, ZoneOffset.UTC);
    @Autowired EntityManager entidades;
    @Autowired ServicoNotificacao notificacoes;
    @Autowired PlatformTransactionManager transacoes;
    @Autowired JdbcTemplate jdbc;
    @Autowired RepositorioNotificacao repositorio;
    @Autowired MockMvc mvc;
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

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 120, 1200})
    void leituraColetivaNaoMaterializaCaixa(int quantidade) {
        medirColetiva(quantidade, true);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 120, 1200})
    void exclusaoColetivaNaoMaterializaCaixa(int quantidade) {
        medirColetiva(quantidade, false);
    }

    private void medirColetiva(int quantidade, boolean leitura) {
        criarMensagens(quantidade, 3);
        var estatisticas = entidades.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        estatisticas.clear();
        try (var sql = ContadorConsultasSql.iniciar()) {
            if (leitura) assertEquals(quantidade, notificacoes.marcarTodasComoLidas(destinatario.getId()));
            else notificacoes.excluirTodasDoUsuario(destinatario.getId());
            long carregadas = estatisticas.getEntityLoadCount();
            System.out.printf("C4_ESCALA operacao=%s entrada=%d entidades=%d sql=%d%n",
                    leitura ? "ler" : "excluir", quantidade, carregadas, sql.consultas().size());
            assertEquals(0, carregadas, "A ação coletiva não deve materializar mensagens");
            assertEquals(1, sql.consultas().size());
            assertTrue(sql.consultas().getFirst().stripLeading().toLowerCase(Locale.ROOT)
                    .startsWith(leitura ? "update " : "delete "));
        }
        assertEquals(leitura ? quantidade : 0, quantidade(destinatario));
        assertEquals(0, notificacoes.contarNaoLidas(destinatario.getId()));
        assertEquals(3, notificacoes.contarNaoLidas(outro.getId()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void operacaoColetivaParticipaDoRollbackExterno(boolean leitura) {
        criarMensagens(3, 2);
        assertThrows(FalhaSintetica.class, () -> new TransactionTemplate(transacoes).executeWithoutResult(status -> {
            if (leitura) assertEquals(3, notificacoes.marcarTodasComoLidas(destinatario.getId()));
            else notificacoes.excluirTodasDoUsuario(destinatario.getId());
            throw new FalhaSintetica();
        }));
        assertEquals(3, quantidade(destinatario));
        assertEquals(3, notificacoes.contarNaoLidas(destinatario.getId()));
        assertEquals(0L, jdbc.queryForObject(
                "select count(*) from notificacoes where usuario_id = ? and lida_em is not null",
                Long.class, destinatario.getId()));
        assertEquals(2, notificacoes.contarNaoLidas(outro.getId()));
    }

    @Test
    void preservaLeiturasAnterioresEIncluiMensagensNovasSomenteNaProximaChamada() {
        var antiga = aviso(destinatario, "Já lida");
        LocalDateTime primeira = AGORA.minusDays(1);
        jdbc.update("update notificacoes set lida = true, lida_em = ? where id = ?",
                Timestamp.valueOf(primeira), antiga.id());
        criarMensagens(3, 1);
        assertEquals(3, notificacoes.marcarTodasComoLidas(destinatario.getId()));
        var nova = aviso(destinatario, "Chegou depois");
        assertEquals(1, notificacoes.contarNaoLidas(destinatario.getId()));
        new TransactionTemplate(transacoes).executeWithoutResult(status ->
                assertEquals(1, noInstante(AGORA.plusMinutes(1)).marcarTodasComoLidas(destinatario.getId())));
        assertEquals(primeira, lidaEm(antiga.id()));
        assertEquals(AGORA.plusMinutes(1), lidaEm(nova.id()));
        assertEquals(0, notificacoes.marcarTodasComoLidas(destinatario.getId()));
        assertEquals(1, notificacoes.contarNaoLidas(outro.getId()));
    }

    @Test
    void flushPreservaLeituraPendenteSemDestacarEntidadesDaTransacaoExterna() {
        var mensagem = aviso(destinatario, "Leitura pendente");
        criarMensagens(2, 0);
        LocalDateTime primeira = AGORA.minusMinutes(1);
        new TransactionTemplate(transacoes).executeWithoutResult(status -> {
            var conta = entidades.find(Usuario.class, destinatario.getId());
            var lida = entidades.find(Notificacao.class, mensagem.id());
            lida.marcarComoLida(primeira);
            conta.setTelefone("62000000000");
            assertEquals(2, notificacoes.marcarTodasComoLidas(destinatario.getId()));
            assertTrue(entidades.contains(conta));
            assertTrue(entidades.contains(lida));
            assertEquals(primeira, noInstante(AGORA.plusMinutes(1))
                    .marcarComoLida(mensagem.id(), destinatario.getId()).lidaEm());
            assertTrue(notificacoes.listarDoUsuario(destinatario.getId()).stream().allMatch(item -> item != null && item.lida()));
            conta.setTelefone("62000000001");
        });
        assertEquals("62000000001", jdbc.queryForObject("select telefone from usuarios where id = ?",
                String.class, destinatario.getId()));
        assertEquals(primeira, lidaEm(mensagem.id()));
    }

    @Test
    void leituraIndividualEListaNaoReutilizamEstadoAnteriorAoComandoColetivo() {
        var mensagem = aviso(destinatario, "Ainda gerenciada");
        new TransactionTemplate(transacoes).executeWithoutResult(status -> {
            var anterior = entidades.find(Notificacao.class, mensagem.id());
            assertFalse(anterior.getLida());
            assertEquals(1, notificacoes.marcarTodasComoLidas(destinatario.getId()));
            assertTrue(entidades.contains(anterior));
            var resposta = noInstante(AGORA.plusMinutes(1)).marcarComoLida(mensagem.id(), destinatario.getId());
            assertTrue(resposta.lida());
            assertEquals(AGORA, resposta.lidaEm());
            assertTrue(notificacoes.listarDoUsuario(destinatario.getId()).getFirst().lida());
        });
        assertEquals(AGORA, lidaEm(mensagem.id()));
    }

    @Test
    void duasLeiturasColetivasConcorrentesContamCadaMensagemUmaVez() throws Exception {
        criarMensagens(25, 2);
        var prontas = new CountDownLatch(2);
        var iniciar = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var primeira = executor.submit(() -> new TransactionTemplate(transacoes).execute(status -> {
                prontas.countDown(); aguardar(iniciar);
                return executarLeitura(true, null, AGORA);
            }));
            var segunda = executor.submit(() -> new TransactionTemplate(transacoes).execute(status -> {
                prontas.countDown(); aguardar(iniciar);
                return executarLeitura(true, null, AGORA.plusMinutes(1));
            }));
            aguardar(prontas); iniciar.countDown();
            var a = Objects.requireNonNull(primeira.get(20, TimeUnit.SECONDS));
            var b = Objects.requireNonNull(segunda.get(20, TimeUnit.SECONDS));
            assertEquals(25, a.alteradas() + b.alteradas());
            LocalDateTime vencedor = a.alteradas() == 25 ? AGORA : AGORA.plusMinutes(1);
            assertEquals(25L, jdbc.queryForObject(
                    "select count(*) from notificacoes where usuario_id = ? and lida_em = ?",
                    Long.class, destinatario.getId(), Timestamp.valueOf(vencedor)));
            assertEquals(2, notificacoes.contarNaoLidas(outro.getId()));
        } finally {
            iniciar.countDown(); executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void leituraIndividualEColetivaConcorrentesPreservamPrimeiroInstante(boolean coletivaPrimeiro) throws Exception {
        var mensagem = aviso(destinatario, "Disputa da primeira leitura");
        var primeiraExecutada = new CountDownLatch(1);
        var segundaIniciada = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var primeira = executor.submit(() -> new TransactionTemplate(transacoes).execute(status -> {
                var resultado = executarLeitura(coletivaPrimeiro, mensagem.id(), AGORA);
                primeiraExecutada.countDown(); aguardar(segundaIniciada);
                return resultado;
            }));
            var segunda = executor.submit(() -> {
                aguardar(primeiraExecutada);
                return new TransactionTemplate(transacoes).execute(status -> {
                    segundaIniciada.countDown();
                    return executarLeitura(!coletivaPrimeiro, mensagem.id(), AGORA.plusMinutes(1));
                });
            });
            var a = Objects.requireNonNull(primeira.get(20, TimeUnit.SECONDS));
            var b = Objects.requireNonNull(segunda.get(20, TimeUnit.SECONDS));
            assertEquals(coletivaPrimeiro ? 1 : 0, coletivaPrimeiro ? a.alteradas() : b.alteradas());
            assertEquals(AGORA, coletivaPrimeiro ? b.lidaEm() : a.lidaEm());
            assertEquals(AGORA, lidaEm(mensagem.id()));
        } finally {
            primeiraExecutada.countDown(); segundaIniciada.countDown(); executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void endpointColetivoExigeCsrfEUsaContaAutenticadaMesmoComIdForjado() throws Exception {
        criarMensagens(3, 2);
        var seguranca = SecurityContextHolder.createEmptyContext();
        seguranca.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                destinatario.getEmail(), "sintético", List.of(new SimpleGrantedAuthority("ROLE_LEITOR"))));
        var sessao = new MockHttpSession();
        sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, seguranca);
        var csrf = token(sessao);
        mvc.perform(patch("/api/notificacoes/ler-todas").session(sessao))
                .andExpect(status().isForbidden());
        assertEquals(3, notificacoes.contarNaoLidas(destinatario.getId()));
        mvc.perform(patch("/api/notificacoes/ler-todas").session(sessao)
                .header(csrf.getHeaderName(), csrf.getToken()).param("usuarioId", outro.getId().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.quantidade").value(3));
        mvc.perform(patch("/api/notificacoes/ler-todas").session(sessao)
                .header(csrf.getHeaderName(), csrf.getToken()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.quantidade").value(0));
        var anonima = new MockHttpSession();
        var csrfAnonimo = token(anonima);
        mvc.perform(patch("/api/notificacoes/ler-todas").session(anonima)
                .header("Accept", "application/json")
                .header(csrfAnonimo.getHeaderName(), csrfAnonimo.getToken()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        assertEquals(2, notificacoes.contarNaoLidas(outro.getId()));
    }

    private CsrfToken token(MockHttpSession sessao) throws Exception {
        var resposta = mvc.perform(get("/portal").session(sessao)).andExpect(status().isOk()).andReturn();
        return assertInstanceOf(CsrfToken.class, resposta.getRequest().getAttribute("_csrf"));
    }

    private ResultadoLeitura executarLeitura(boolean coletiva, Long id, LocalDateTime instante) {
        var servico = noInstante(instante);
        return coletiva ? new ResultadoLeitura(servico.marcarTodasComoLidas(destinatario.getId()), null)
                : new ResultadoLeitura(-1, servico.marcarComoLida(id, destinatario.getId()).lidaEm());
    }

    private ServicoNotificacao noInstante(LocalDateTime instante) {
        return new ServicoNotificacao(repositorio, Clock.fixed(instante.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    private LocalDateTime lidaEm(Long id) {
        return jdbc.queryForObject("select lida_em from notificacoes where id = ?", LocalDateTime.class, id);
    }

    private static void aguardar(CountDownLatch sinal) {
        try { assertTrue(sinal.await(10, TimeUnit.SECONDS), "Coordenação do teste excedeu o limite"); }
        catch (InterruptedException erro) { Thread.currentThread().interrupt(); throw new AssertionError(erro); }
    }

    private record ResultadoLeitura(int alteradas, LocalDateTime lidaEm) { }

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

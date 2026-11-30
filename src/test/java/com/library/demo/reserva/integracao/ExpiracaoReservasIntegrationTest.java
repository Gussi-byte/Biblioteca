package com.library.demo.reserva.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.reserva.agendamento.TarefaExpiracaoReserva;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;

/** Exercita consultas e commits reais, em banco H2 exclusivo desta classe. */
@SpringBootTest(properties = {
                "spring.config.import=",
                "spring.datasource.url=jdbc:h2:mem:expiracao_multibiblioteca;MODE=PostgreSQL;DB_CLOSE_DELAY=0",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.jpa.show-sql=false",
                "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.library.demo.suporte.ContadorConsultasSql",
                "logging.level.root=WARN",
                "spring.main.banner-mode=off",
                "biblioteca.reserva.verificacao-expiracao-ms=3600000",
                "biblioteca.notificacao.verificacao-lembretes-ms=3600000",
                "spring.security.oauth2.client.registration.google.client-id=test-client-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@Import(ExpiracaoReservasIntegrationTest.RelogioTeste.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ExpiracaoReservasIntegrationTest {

        private static final Instant INSTANTE = Instant.parse("2026-11-23T15:00:00Z");
        private static final LocalDateTime AGORA = LocalDateTime.ofInstant(INSTANTE, ZoneOffset.UTC);

        @Autowired
        private EntityManager entidades;
        @Autowired
        private PlatformTransactionManager transacoes;
        @Autowired
        private SincronizadorAcervoLegado acervoLegado;
        @Autowired
        private RegistroAcervoRepository registros;
        @Autowired
        private ExemplarRepository exemplares;
        @Autowired
        private ReservaRepository reservas;
        @Autowired
        private TarefaExpiracaoReserva tarefa;
        @Autowired
        private JdbcTemplate jdbc;

        @Test
        void deveExpirarPublicasEPrivadasSemAfetarInativasPendentesOuDentroDoPrazo() {
                var casos = Objects.requireNonNull(new TransactionTemplate(transacoes).execute(status -> {
                        Biblioteca publica = criarBiblioteca();
                        publica.publicar();
                        Biblioteca privada = criarBiblioteca();
                        Biblioteca inativa = criarBiblioteca();
                        inativa.desativar();
                        return List.of(
                                        criarReserva(publica, AGORA, true),
                                        criarReserva(privada, AGORA.minusMinutes(1), true),
                                        criarReserva(privada, AGORA.minusMinutes(2), true),
                                        criarReserva(inativa, AGORA.minusMinutes(1), true),
                                        criarReserva(publica, AGORA.plusMinutes(1), true),
                                        criarReserva(privada, AGORA, false));
                }));

                assertEquals(List.of(casos.get(0).bibliotecaId(), casos.get(1).bibliotecaId()),
                                reservas.buscarBibliotecasComReservasVencidas(StatusReserva.APROVADA, AGORA, 0L, PageRequest.of(0, 100)));

                tarefa.expirarReservasVencidas();

                for (int i = 0; i < 3; i++)
                        verificarEstado(casos.get(i), "EXPIRADA", "DISPONIVEL");
                verificarEstado(casos.get(3), "APROVADA", "RESERVADO");
                verificarEstado(casos.get(4), "APROVADA", "RESERVADO");
                verificarEstado(casos.get(5), "PENDENTE", "RESERVADO");
                assertEquals(List.of(), reservas.buscarBibliotecasComReservasVencidas(
                                StatusReserva.APROVADA, AGORA, 0L, PageRequest.of(0, 100)));

                tarefa.expirarReservasVencidas();
                for (int i = 0; i < 3; i++)
                        verificarEstado(casos.get(i), "EXPIRADA", "DISPONIVEL");
        }

        @Test
        void falhaDeveReverterTodaABibliotecaSemImpedirOCommitDaSeguinte() {
                var casos = Objects.requireNonNull(new TransactionTemplate(transacoes).execute(status -> {
                        Biblioteca comFalha = criarBiblioteca();
                        Caso primeiro = criarReserva(comFalha, AGORA.minusMinutes(1), true);
                        Caso segundo = criarReserva(comFalha, AGORA.minusMinutes(1), true);
                        // Inconsistência restrita à fixture: a segunda liberação falhará após a
                        // primeira.
                        exemplares.findById(segundo.exemplarId()).orElseThrow().liberarReserva();
                        Caso seguinte = criarReserva(criarBiblioteca(), AGORA.minusMinutes(1), true);
                        return List.of(primeiro, segundo, seguinte);
                }));

                tarefa.expirarReservasVencidas();

                verificarEstado(casos.get(0), "APROVADA", "RESERVADO");
                assertEquals("APROVADA", jdbc.queryForObject(
                                "select status from reservas where id = ?", String.class, casos.get(1).reservaId()));
                verificarEstado(casos.get(2), "EXPIRADA", "DISPONIVEL");
        }

        @Test
        void deveLimitarTransacaoEContinuarNoProximoCicloSemBloquearOutraBiblioteca() {
                var casos = Objects.requireNonNull(new TransactionTemplate(transacoes).execute(status -> {
                        Biblioteca primeira = criarBiblioteca();
                        Biblioteca outra = criarBiblioteca();
                        var lista = new java.util.ArrayList<Caso>();
                        for (int i = 0; i < 225; i++)
                                lista.add(criarReserva(primeira, AGORA.minusMinutes(1), true));
                        lista.add(criarReserva(outra, AGORA.minusMinutes(1), true));
                        return lista;
                }));
                try (var captura = com.library.demo.suporte.ContadorConsultasSql.iniciar()) {
                        long inicio = System.nanoTime();
                        tarefa.expirarReservasVencidas();
                        long expiradas = jdbc.queryForObject(
                                        "select count(*) from reservas where status = 'EXPIRADA'", Long.class);
                        System.out.printf("ESCALA_EXPIRACAO entrada=226 expiradas=%d duracaoMs=%.3f sqlCapturado=%d%n",
                                        expiradas, (System.nanoTime() - inicio) / 1_000_000.0,
                                        captura.consultas().size());
                        assertEquals(101L, expiradas);
                        org.junit.jupiter.api.Assertions.assertTrue(captura.consultas().stream()
                                        .anyMatch(sql -> sql.toLowerCase(java.util.Locale.ROOT).contains("fetch first")),
                                        "A seleção do lote deve aplicar limite no SQL.");
                }
                verificarEstado(casos.getLast(), "EXPIRADA", "DISPONIVEL");
                // A segunda instituição é atendida mesmo com fila pendente na primeira.
                tarefa.expirarReservasVencidas();
                assertEquals(201L, jdbc.queryForObject(
                                "select count(*) from reservas where status = 'EXPIRADA'", Long.class));
                tarefa.expirarReservasVencidas();
                assertEquals(226L, jdbc.queryForObject(
                                "select count(*) from reservas where status = 'EXPIRADA'", Long.class));
                tarefa.expirarReservasVencidas();
                for (Caso caso : casos) verificarEstado(caso, "EXPIRADA", "DISPONIVEL");
        }
        private Biblioteca criarBiblioteca() {
                Biblioteca biblioteca = new Biblioteca("Biblioteca de teste", "teste-" + UUID.randomUUID());
                entidades.persist(biblioteca);
                return biblioteca;
        }

        private Caso criarReserva(Biblioteca biblioteca, LocalDateTime prazo, boolean aprovada) {
                Usuario usuario = new Usuario();
                String identificador = UUID.randomUUID().toString();
                usuario.setNomeUsuario("Leitor " + identificador);
                usuario.setEmail(identificador + "@biblioteca.test");
                usuario.setSenha("somente-fixture-sem-autenticacao");
                usuario.setPerfil(PerfilUsuario.LEITOR);
                usuario.setAtivo(true);
                entidades.persist(usuario);

                Obra obra = new Obra();
                obra.setTitulo("Obra " + identificador);
                obra.associarBiblioteca(biblioteca);
                obra.setStatus(StatusObra.RESERVADO);
                entidades.persist(obra);
                acervoLegado.criarPara(obra);
                var registro = registros.findByObraLegadaIdAndBibliotecaId(
                                obra.getId(), biblioteca.getId()).orElseThrow();
                var exemplar = exemplares.findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
                                registro.getId(), biblioteca.getId()).orElseThrow();
                Reserva reserva = Reserva.builder().obra(obra).registroAcervo(registro)
                                .usuario(usuario).criadoEm(AGORA.minusDays(2)).build();
                if (aprovada)
                        reserva.aprovar(AGORA.minusDays(1), prazo);
                entidades.persist(reserva);
                return new Caso(biblioteca.getId(), obra.getId(), exemplar.getId(), reserva.getId());
        }

        private void verificarEstado(Caso caso, String statusReserva, String statusAcervo) {
                assertEquals(statusReserva, jdbc.queryForObject(
                                "select status from reservas where id = ?", String.class, caso.reservaId()));
                assertEquals(statusAcervo, jdbc.queryForObject(
                                "select status from obras where id = ?", String.class, caso.obraId()));
                assertEquals(statusAcervo, jdbc.queryForObject(
                                "select status from exemplares where id = ?", String.class, caso.exemplarId()));
        }

        private record Caso(Long bibliotecaId, Long obraId, Long exemplarId, Long reservaId) {
        }

        @TestConfiguration(proxyBeanMethods = false)
        static class RelogioTeste {
                @Bean
                @Primary
                Clock relogioExpiracao() {
                        return Clock.fixed(INSTANTE, ZoneOffset.UTC);
                }
        }
}

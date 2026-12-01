package com.library.demo.notificacao.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.notificacao.aplicacao.ServicoLembreteNotificacao;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.suporte.ContadorConsultasSql;
import com.library.demo.usuario.dominio.Usuario;

/** Mede consultas e testa lotes reais, continuação e ausência de reenvio em H2 isolado. */
@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:lembretes_lotes;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.show-sql=false",
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "spring.jpa.properties.hibernate.query.fail_on_pagination_over_collection_fetch=true",
        "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.library.demo.suporte.ContadorConsultasSql",
        "logging.level.root=WARN", "spring.main.banner-mode=off",
        "biblioteca.reserva.verificacao-expiracao-ms=3600000",
        "biblioteca.notificacao.verificacao-lembretes-ms=3600000",
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@Import(LembretesEmLoteIntegrationTest.RelogioTeste.class)
@Transactional
@DirtiesContext
class LembretesEmLoteIntegrationTest {
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 30, 12, 0);
    @Autowired EntityManager entidades;
    @Autowired SincronizadorAcervoLegado acervo;
    @Autowired RegistroAcervoRepository registros;
    @Autowired ExemplarRepository exemplares;
    @Autowired ServicoLembreteNotificacao lembretes;

    @ParameterizedTest
    @ValueSource(ints = {25, 250})
    void limitaNoSqlEContinuaSemPularOuReenviar(int quantidade) {
        var biblioteca = new Biblioteca("Escala sintética", "escala-" + UUID.randomUUID());
        entidades.persist(biblioteca);
        for (int i = 0; i < quantidade; i++) criarPar(biblioteca);
        entidades.flush();
        entidades.clear(); // A medição não pode aproveitar entidades da preparação.
        var estatisticas = entidades.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        estatisticas.clear();
        long heapAntes = heapUsado();
        long inicio = System.nanoTime();
        ServicoLembreteNotificacao.Resultado resultado;
        try (var captura = ContadorConsultasSql.iniciar()) {
            resultado = lembretes.processarLembretes();
            entidades.flush();
            long heapDepois = heapUsado();
            System.out.printf("ESCALA_LEMBRETES entradaPorTipo=%d reservas=%d emprestimos=%d sql=%d entidades=%d duracaoMs=%.3f deltaHeapBytes=%d%n",
                    quantidade, resultado.reservasAvisadas(), resultado.emprestimosAvisados(),
                    captura.consultas().size(), estatisticas.getEntityLoadCount(),
                    (System.nanoTime() - inicio) / 1_000_000.0, heapDepois - heapAntes);
            assertEquals(Math.min(100, quantidade), resultado.reservasAvisadas());
            assertEquals(Math.min(100, quantidade), resultado.emprestimosAvisados());
            // Limite deve estar no SQL, e não num subList após carregar o banco inteiro.
            assertEquals(2, captura.consultas().stream().filter(sql -> {
                String texto = sql.toLowerCase(java.util.Locale.ROOT);
                return texto.startsWith("select") && (texto.contains("fetch first") || texto.contains(" limit "));
            }).count());
        }
        int processados = resultado.reservasAvisadas();
        while (processados < quantidade) {
            entidades.clear();
            var proximo = lembretes.processarLembretes();
            assertTrue(proximo.reservasAvisadas() > 0 && proximo.reservasAvisadas() <= 100);
            assertEquals(proximo.reservasAvisadas(), proximo.emprestimosAvisados());
            processados += proximo.reservasAvisadas();
            entidades.flush();
        }
        assertEquals(quantidade, processados);
        entidades.clear();
        assertEquals(new ServicoLembreteNotificacao.Resultado(0, 0), lembretes.processarLembretes());
        assertEquals(2L * quantidade, entidades.createQuery("select count(n) from Notificacao n", Long.class).getSingleResult());
    }

    private void criarPar(Biblioteca biblioteca) {
        String id = UUID.randomUUID().toString();
        var usuario = new Usuario();
        usuario.setNomeUsuario("Leitor " + id);
        usuario.setEmail(id + "@biblioteca.test");
        usuario.setSenha("somente-fixture-sem-autenticacao");
        entidades.persist(usuario);
        Obra reservada = criarObra(biblioteca, StatusObra.RESERVADO);
        var registro = registros.findByObraLegadaIdAndBibliotecaId(reservada.getId(), biblioteca.getId()).orElseThrow();
        var reserva = Reserva.builder().obra(reservada).registroAcervo(registro).usuario(usuario)
                .criadoEm(AGORA.minusDays(2)).build();
        reserva.aprovar(AGORA.minusDays(1), AGORA.plusHours(12));
        entidades.persist(reserva);
        Obra emprestada = criarObra(biblioteca, StatusObra.EMPRESTADO);
        var outroRegistro = registros.findByObraLegadaIdAndBibliotecaId(emprestada.getId(), biblioteca.getId()).orElseThrow();
        var exemplar = exemplares.findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(outroRegistro.getId(), biblioteca.getId()).orElseThrow();
        var emprestimo = new Emprestimo();
        emprestimo.vincularAoAcervo(emprestada, outroRegistro, exemplar);
        emprestimo.setUsuario(usuario);
        emprestimo.setDataEmprestimo(LocalDate.of(2026, 11, 23));
        emprestimo.setDataDevolucaoPrevista(AGORA.toLocalDate().plusDays(1));
        entidades.persist(emprestimo);
    }

    private Obra criarObra(Biblioteca biblioteca, StatusObra status) {
        var obra = new Obra();
        obra.associarBiblioteca(biblioteca);
        obra.setTitulo("Obra sintética " + UUID.randomUUID());
        obra.setStatus(status);
        entidades.persist(obra);
        acervo.criarPara(obra);
        return obra;
    }

    private long heapUsado() {
        return Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class RelogioTeste {
        @Bean @Primary Clock relogioLembretes() {
            return Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
        }
    }
}

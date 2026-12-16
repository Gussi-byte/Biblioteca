package com.library.demo.biblioteca.integracao;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import com.library.demo.biblioteca.dominio.*;
import com.library.demo.biblioteca.persistencia.SolicitacaoCriacaoBibliotecaRepository;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.suporte.BancoPostgresTeste;
import jakarta.persistence.EntityManager;

/** Confirma o mapeamento JPA sobre Flyway, em H2 ou PostgreSQL descartável. */
@SpringBootTest(properties = {
    "spring.config.import=", "spring.datasource.url=jdbc:h2:mem:solicitacoes_jpa;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.show-sql=false", "logging.level.root=WARN",
    "spring.main.banner-mode=off", "debug=false", "biblioteca.suporte.habilitado=false",
    "biblioteca.engajamento.habilitado=false", "biblioteca.reserva.verificacao-expiracao-ms=3600000",
    "biblioteca.notificacao.verificacao-lembretes-ms=3600000",
    "spring.security.oauth2.client.registration.google.client-id=test-client-id",
    "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@Transactional
@DirtiesContext
class SolicitacaoCriacaoBibliotecaPersistenciaTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entidades;
    @Autowired SolicitacaoCriacaoBibliotecaRepository pedidos;

    @DynamicPropertySource static void postgres(DynamicPropertyRegistry registro) {
        BancoPostgresTeste.configurarSeInformado(registro);
    }

    @BeforeEach void conta() {
        jdbc.update("""
                INSERT INTO usuarios(id,nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em)
                VALUES (940001,'Solicitante sintético','solicitante@biblioteca.test','hash-sintetico',
                    'LEITOR',true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)
                """);
    }

    private SolicitacaoCriacaoBiblioteca pedido(VisibilidadeBiblioteca visibilidade) {
        var dados = new DadosBibliotecaSolicitada("Biblioteca de teste", visibilidade,
                "Descrição com acentuação.", "Brasil", "Recife", "PE", "Rua de teste");
        return new SolicitacaoCriacaoBiblioteca(entidades.getReference(Usuario.class, 940001L), dados,
                List.of(new HorarioBibliotecaSolicitada(6, LocalTime.of(9, 0), LocalTime.of(18, 0)),
                        new HorarioBibliotecaSolicitada(0, LocalTime.of(8, 0), LocalTime.NOON)),
                Instant.parse("2026-12-11T12:00:00Z"));
    }

    @Test void persisteApresentacaoEHorariosSemCriarBibliotecaOuVinculo() {
        long bibliotecasAntes = jdbc.queryForObject("SELECT COUNT(*) FROM bibliotecas", Long.class);
        long vinculosAntes = jdbc.queryForObject("SELECT COUNT(*) FROM usuario_biblioteca", Long.class);
        var salvo = pedidos.saveAndFlush(pedido(VisibilidadeBiblioteca.PRIVADA));
        entidades.clear();
        var lido = pedidos.findBySolicitanteId(940001L).orElseThrow();
        assertEquals(salvo.getId(), lido.getId());
        assertEquals("Biblioteca de teste", lido.getDados().getNome());
        assertEquals(VisibilidadeBiblioteca.PRIVADA, lido.getDados().getVisibilidade());
        assertEquals("Descrição com acentuação.", lido.getDados().getDescricao());
        assertEquals("Brasil", lido.getDados().getPais());
        assertEquals("Recife", lido.getDados().getCidade());
        assertEquals("PE", lido.getDados().getRegiao());
        assertEquals("Rua de teste", lido.getDados().getEndereco());
        assertEquals(Instant.parse("2026-12-11T12:00:00Z"), lido.getCriadoEm());
        assertEquals(List.of(0, 6), lido.getHorarios().stream().map(horario -> horario.getDia()).toList());
        assertEquals(LocalTime.of(8, 0), lido.getHorarios().getFirst().getInicio());
        assertEquals(LocalTime.NOON, lido.getHorarios().getFirst().getFim());
        assertTrue(pedidos.existsBySolicitanteIdAndEstado(940001L, com.library.demo.biblioteca.dominio.EstadoSolicitacaoBiblioteca.PENDENTE));
        assertFalse(pedidos.existsBySolicitanteIdAndEstado(940002L, com.library.demo.biblioteca.dominio.EstadoSolicitacaoBiblioteca.PENDENTE));
        assertEquals(bibliotecasAntes, jdbc.queryForObject("SELECT COUNT(*) FROM bibliotecas", Long.class));
        assertEquals(vinculosAntes, jdbc.queryForObject("SELECT COUNT(*) FROM usuario_biblioteca", Long.class));
    }

    @Test void salvaPedidoPublicoSemHorariosInformados() {
        var dados = new DadosBibliotecaSolicitada("Biblioteca pública", VisibilidadeBiblioteca.PUBLICA,
                null, "Brasil", "Recife", null, null);
        var pedido = new SolicitacaoCriacaoBiblioteca(entidades.getReference(Usuario.class, 940001L), dados,
                List.of(), Instant.parse("2026-12-11T12:00:00Z"));
        pedidos.saveAndFlush(pedido);
        entidades.clear();
        var lido = pedidos.findBySolicitanteId(940001L).orElseThrow();
        assertEquals(VisibilidadeBiblioteca.PUBLICA, lido.getDados().getVisibilidade());
        assertTrue(lido.getHorarios().isEmpty());
        assertNull(lido.getDados().getDescricao());
        assertNull(lido.getDados().getRegiao());
        assertNull(lido.getDados().getEndereco());
    }

    @Test void segundaGravacaoDaContaERecusadaPelaConstraint() {
        pedidos.saveAndFlush(pedido(VisibilidadeBiblioteca.PUBLICA));
        assertThrows(DataIntegrityViolationException.class,
                () -> pedidos.saveAndFlush(pedido(VisibilidadeBiblioteca.PRIVADA)));
    }
}

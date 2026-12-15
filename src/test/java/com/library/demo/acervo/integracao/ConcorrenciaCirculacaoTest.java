package com.library.demo.acervo.integracao;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.persistencia.ObraRepository;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.emprestimo.aplicacao.AtendimentoReservaService;
import com.library.demo.emprestimo.aplicacao.EmprestimoService;
import com.library.demo.emprestimo.aplicacao.dto.AtendimentoReservaRequest;
import com.library.demo.emprestimo.aplicacao.dto.EmprestimoCriacaoRequest;
import com.library.demo.reserva.aplicacao.ReservaService;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.suporte.BancoPostgresTeste;

/**
 * Transações/threads independentes: não usa o lock HTTP nem simula
 * repositórios.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:circulacao_concorrente;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=3000",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate", "biblioteca.logs.persistir=false", "logging.level.root=WARN",
        "spring.main.banner-mode=off", "debug=false",
        "REMEMBER_ME_KEY=chave-sintetica-estavel-apenas-para-este-teste",
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ConcorrenciaCirculacaoTest {
    @DynamicPropertySource
    static void configurarPostgresIsolado(DynamicPropertyRegistry propriedades) {
        BancoPostgresTeste.configurarSeInformado(propriedades);
    }

    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private ObraRepository obras;
    @Autowired
    private ServicoBibliotecaAtual biblioteca;
    @Autowired
    private ServicoVinculoBiblioteca vinculos;
    @Autowired
    private SincronizadorAcervoLegado estrutura;
    @Autowired
    private ReservaService reservas;
    @Autowired
    private EmprestimoService emprestimos;
    @Autowired
    private AtendimentoReservaService atendimento;
    @Autowired
    private PlatformTransactionManager transacoes;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void duasReservasDaMesmaObraConfirmamUmaUnicaSolicitacao() throws Exception {
        var dados = dados();
        disputar(() -> reservas.criarParaUsuario(dados.usuario(), dados.obra()),
                () -> reservas.criarParaUsuario(dados.usuario(), dados.obra()));
        assertEquals(1, contar("reservas", dados.obra()));
        assertEquals("RESERVADO", statusObra(dados.obra()));
    }

    @Test
    void doisEmprestimosNaoConsomemOMesmoExemplar() throws Exception {
        var dados = dados();
        disputar(() -> emprestimos.criar(pedido(dados)), () -> emprestimos.criar(pedido(dados)));
        assertEquals(1, contar("emprestimos", dados.obra()));
        assertEquals("EMPRESTADO", statusObra(dados.obra()));
    }

    @Test
    void reservaEEmprestimoDisputandoObraNaoSaoConfirmadosJuntos() throws Exception {
        var dados = dados();
        disputar(() -> reservas.criarParaUsuario(dados.usuario(), dados.obra()),
                () -> emprestimos.criar(pedido(dados)));
        assertEquals(1, contar("reservas", dados.obra()) + contar("emprestimos", dados.obra()));
    }

    @Test
    void doisCancelamentosNaoRepetemATransicao() throws Exception {
        var dados = dados();
        Long reserva = reservas.criarParaUsuario(dados.usuario(), dados.obra()).id();
        disputar(() -> reservas.cancelarDoUsuario(reserva, dados.usuario()),
                () -> reservas.cancelarDoUsuario(reserva, dados.usuario()));
        assertEquals("CANCELADA",
                jdbc.queryForObject("select status from reservas where id = ?", String.class, reserva));
        assertEquals("DISPONIVEL", statusObra(dados.obra()));
    }

    @RepeatedTest(5)
    void cancelamentoERetiradaNaoDeixamReservaCanceladaComEmprestimoConfirmado() throws Exception {
        var dados = dados();
        Long reserva = reservas.criarParaUsuario(dados.usuario(), dados.obra()).id();
        reservas.aprovarAdministrativa(reserva);
        disputar(() -> reservas.cancelarDoUsuario(reserva, dados.usuario()), () -> atendimento.atender(reserva,
                new AtendimentoReservaRequest(LocalDate.now(), LocalDate.now().plusDays(7), null)));
        String estado = jdbc.queryForObject("select status from reservas where id = ?", String.class, reserva);
        if (estado.equals("CANCELADA")) {
            assertEquals(0, contar("emprestimos", dados.obra()));
            assertEquals("DISPONIVEL", statusObra(dados.obra()));
        } else {
            assertEquals("ATENDIDA", estado);
            assertEquals(1, contar("emprestimos", dados.obra()));
            assertEquals("EMPRESTADO", statusObra(dados.obra()));
        }
    }

    private void disputar(Callable<?> primeira, Callable<?> segunda) throws Exception {
        var iniciar = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a = executor.submit(() -> executar(iniciar, primeira));
            var b = executor.submit(() -> executar(iniciar, segunda));
            iniciar.countDown();
            assertEquals(1, (a.get(15, TimeUnit.SECONDS) ? 1 : 0) + (b.get(15, TimeUnit.SECONDS) ? 1 : 0));
        }
    }

    private boolean executar(CountDownLatch iniciar, Callable<?> operacao) throws Exception {
        iniciar.await();
        try {
            operacao.call();
            return true;
        }
        // Deadlocks, timeouts e outros erros de banco devem reprovar o teste.
        catch (IllegalArgumentException | ExcecaoConflitoNegocio | ObjectOptimisticLockingFailureException conflito) {
            return false;
        }
    }

    private Dados dados() {
        return new TransactionTemplate(transacoes).execute(status -> {
            var usuario = new Usuario();
            usuario.setNomeUsuario("Concorrência " + UUID.randomUUID());
            usuario.setEmail(UUID.randomUUID() + "@biblioteca.test");
            usuario.setSenha("nao-utilizada-pelo-teste");
            usuario = usuarios.saveAndFlush(usuario);
            vinculos.garantirVinculoAtual(usuario);
            var obra = new Obra();
            obra.associarBiblioteca(biblioteca.obter());
            obra.setTitulo("Obra " + UUID.randomUUID());
            obra = obras.saveAndFlush(obra);
            estrutura.criarPara(obra);
            return new Dados(usuario.getId(), obra.getId());
        });
    }

    private EmprestimoCriacaoRequest pedido(Dados dados) {
        var pedido = new EmprestimoCriacaoRequest();
        pedido.setUsuarioId(dados.usuario());
        pedido.setObraId(dados.obra());
        pedido.setDataEmprestimo(LocalDate.now());
        pedido.setDataDevolucaoPrevista(LocalDate.now().plusDays(7));
        return pedido;
    }

    private int contar(String tabela, Long obra) {
        assertTrue(List.of("reservas", "emprestimos").contains(tabela));
        return jdbc.queryForObject("select count(*) from " + tabela + " where obra_id = ?", Integer.class, obra);
    }

    private String statusObra(Long obra) {
        return jdbc.queryForObject("select status from obras where id = ?", String.class, obra);
    }

    private record Dados(Long usuario, Long obra) {
    }
}

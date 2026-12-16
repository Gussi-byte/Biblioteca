package com.library.demo.biblioteca.integracao;

import com.library.demo.suporte.ContextoAplicacaoHttp;
import static com.library.demo.biblioteca.integracao.ApoioSolicitacoesBiblioteca.*;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import com.library.demo.biblioteca.aplicacao.*;
import com.library.demo.biblioteca.aplicacao.dto.*;
import com.library.demo.biblioteca.dominio.*;

/** Chamadas independentes sem lock de sessão: a garantia precisa vir das transações e do banco. */
@CenarioSolicitacoesBiblioteca
class ConcorrenciaSolicitacoesBibliotecaTest extends ContextoAplicacaoHttp {
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    private ApoioSolicitacoesBiblioteca cenario;
    @org.junit.jupiter.api.BeforeEach void prepararCenario() {
        cenario = new ApoioSolicitacoesBiblioteca(jdbc, mvc, ConcorrenciaSolicitacoesBibliotecaTest::sessaoComPapel);
    }
    @Autowired ServicoSolicitacoesBiblioteca comandos;
    private Authentication autenticacao(long conta) {
        return UsernamePasswordAuthenticationToken.authenticated(cenario.email(conta), "sintetico",
                List.of(new SimpleGrantedAuthority("ROLE_PORTAL")));
    }
    private PedidoBibliotecaRequest pedido(UUID chave) {
        return new PedidoBibliotecaRequest(chave, "Concorrente " + cenario.donoId, VisibilidadeBiblioteca.PRIVADA,
                null, "Brasil", "Recife", null, null, List.of(), null);
    }
    private <T> List<T> disputar(Callable<T> primeira, Callable<T> segunda) throws Exception {
        var prontas = new CountDownLatch(2);
        var iniciar = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a = executor.submit(() -> { prontas.countDown(); iniciar.await(); return primeira.call(); });
            var b = executor.submit(() -> { prontas.countDown(); iniciar.await(); return segunda.call(); });
            assertTrue(prontas.await(5, TimeUnit.SECONDS));
            iniciar.countDown();
            return List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
        }
    }
    @AfterEach void limparApenasContasSinteticasDoCenario() {
        jdbc.update("delete from usuario_biblioteca where usuario_id in (?,?)", cenario.donoId, cenario.terceiroId);
        jdbc.update("delete from bibliotecas where proprietario_id in (?,?)", cenario.donoId, cenario.terceiroId);
        jdbc.update("delete from solicitacoes_criacao_biblioteca where solicitante_id in (?,?)", cenario.donoId, cenario.terceiroId);
        jdbc.update("delete from usuarios where id in (?,?,?)", cenario.donoId, cenario.terceiroId, MODERADOR);
    }
    @Test void mesmoEnvioConcorrenteRetornaMesmoProtocolo() throws Exception {
        UUID chave = UUID.randomUUID();
        var resultados = disputar(() -> comandos.enviar(autenticacao(cenario.donoId), pedido(chave)),
                () -> comandos.enviar(autenticacao(cenario.donoId), pedido(chave)));
        assertEquals(resultados.getFirst().id(), resultados.getLast().id());
        assertEquals(1L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where solicitante_id = ?", Long.class, cenario.donoId));
    }
    @Test void chavesDiferentesNaoCriamDoisPedidosPendentes() throws Exception {
        Callable<String> tentativa = () -> {
            try { return comandos.enviar(autenticacao(cenario.donoId), pedido(UUID.randomUUID())).estado().name(); }
            catch (LimiteSolicitacaoBiblioteca esperado) { return "LIMITADO"; }
        };
        var resultados = disputar(tentativa, tentativa);
        assertEquals(1, resultados.stream().filter("PENDENTE"::equals).count());
        assertEquals(1, resultados.stream().filter("LIMITADO"::equals).count());
        assertEquals(1L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where solicitante_id = ?", Long.class, cenario.donoId));
    }
    @Test void duasAprovacoesCriamUmaBibliotecaEUmDono() throws Exception {
        UUID id = comandos.enviar(autenticacao(cenario.donoId), pedido(UUID.randomUUID())).id();
        var decisao = new DecisaoBibliotecaRequest(true, ClassificacaoBiblioteca.PESSOAL, "", null);
        var resultados = disputar(() -> comandos.decidir(autenticacao(MODERADOR), id, decisao),
                () -> comandos.decidir(autenticacao(MODERADOR), id, decisao));
        assertEquals(resultados.getFirst().bibliotecaId(), resultados.getLast().bibliotecaId());
        assertEquals(1L, jdbc.queryForObject("select count(*) from bibliotecas where proprietario_id = ?", Long.class, cenario.donoId));
        assertEquals(1L, jdbc.queryForObject("select count(*) from usuario_biblioteca where usuario_id = ?", Long.class, cenario.donoId));
        assertEquals("LEITOR", jdbc.queryForObject("select perfil from usuarios where id = ?", String.class, cenario.donoId));
    }
}

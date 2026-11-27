package com.library.demo.usuario.unitario.seguranca;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import com.library.demo.usuario.seguranca.FiltroSerializacaoSessao;

/**
 * Confere a ordenação das escritas da mesma sessão sem bloquear outras sessões.
 */
class SerializacaoSessaoTest {
    @Test
    void escritasDaMesmaSessaoAguardamMasOutroDispositivoContinua() throws Exception {
        var filtro = new FiltroSerializacaoSessao();
        var sessao = new MockHttpSession();
        var entrou = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        var segundaTentou = new CountDownLatch(1);
        try (var tarefas = Executors.newFixedThreadPool(3)) {
            try {
                var primeira = tarefas.submit(() -> {
                    filtro.doFilter(requisicao(sessao), new MockHttpServletResponse(), (req, resp) -> {
                        entrou.countDown();
                        try {
                            assertTrue(liberar.await(5, TimeUnit.SECONDS));
                        } catch (InterruptedException interrompida) {
                            Thread.currentThread().interrupt();
                            throw new AssertionError(interrompida);
                        }
                    });
                    return true;
                });
                assertTrue(entrou.await(2, TimeUnit.SECONDS));
                var segunda = tarefas.submit(() -> {
                    segundaTentou.countDown();
                    filtro.doFilter(requisicao(sessao), new MockHttpServletResponse(), (req, resp) -> {
                    });
                    return true;
                });
                assertTrue(segundaTentou.await(2, TimeUnit.SECONDS));
                assertThrows(TimeoutException.class, () -> segunda.get(100, TimeUnit.MILLISECONDS));
                var outro = tarefas.submit(() -> {
                    filtro.doFilter(requisicao(new MockHttpSession()), new MockHttpServletResponse(), (req, resp) -> {
                    });
                    return true;
                });
                assertTrue(outro.get(2, TimeUnit.SECONDS));
                liberar.countDown();
                assertTrue(primeira.get(2, TimeUnit.SECONDS));
                assertTrue(segunda.get(2, TimeUnit.SECONDS));
            } finally {
                liberar.countDown();
            }
        }
    }

    private MockHttpServletRequest requisicao(MockHttpSession sessao) {
        var requisicao = new MockHttpServletRequest("POST", "/api/reservas");
        requisicao.setSession(sessao);
        return requisicao;
    }
}

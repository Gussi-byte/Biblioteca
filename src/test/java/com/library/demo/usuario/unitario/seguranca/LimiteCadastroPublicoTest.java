package com.library.demo.usuario.unitario.seguranca;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import com.library.demo.usuario.aplicacao.dto.UsuarioCriacaoRequest;
import com.library.demo.usuario.web.LimiteCadastroPublico;
import com.library.demo.usuario.web.controller.UsuarioRestController;

/** Exercita contenção e liberação sem banco, IPs reais ou processamento de senhas. */
class LimiteCadastroPublicoTest {
    private HandlerMethod cadastro() throws Exception {
        return new HandlerMethod(new UsuarioRestController(null, null, null),
                UsuarioRestController.class.getMethod("cadastrar", UsuarioCriacaoRequest.class));
    }

    @Test
    void cinquentaTentativasMantemNoMaximoQuatroCadastrosAtivos() throws Exception {
        var limite = new LimiteCadastroPublico(4);
        var metodo = cadastro();
        var tentaram = new CountDownLatch(50);
        var liberar = new CountDownLatch(1);
        var aceitos = new AtomicInteger();
        var recusados = new AtomicInteger();
        try (var executor = Executors.newFixedThreadPool(50)) {
            var tarefas = new ArrayList<Future<?>>();
            try {
                for (int i = 0; i < 50; i++) tarefas.add(executor.submit(() -> {
                    var req = new MockHttpServletRequest();
                    var res = new MockHttpServletResponse();
                    boolean entrou = false;
                    try {
                        entrou = limite.preHandle(req, res, metodo);
                        if (entrou) aceitos.incrementAndGet();
                        else {
                            recusados.incrementAndGet();
                            assertEquals(429, res.getStatus());
                            assertEquals("2", res.getHeader("Retry-After"));
                        }
                        tentaram.countDown();
                        if (entrou) assertTrue(liberar.await(10, TimeUnit.SECONDS));
                    } finally {
                        if (entrou) limite.afterCompletion(req, res, metodo, null);
                    }
                    return null;
                }));
                assertTrue(tentaram.await(10, TimeUnit.SECONDS));
                assertEquals(4, aceitos.get());
                assertEquals(46, recusados.get());
            } finally { liberar.countDown(); }
            for (var tarefa : tarefas) tarefa.get(10, TimeUnit.SECONDS);
        }
        var req = new MockHttpServletRequest();
        assertTrue(limite.preHandle(req, new MockHttpServletResponse(), metodo));
        limite.afterCompletion(req, new MockHttpServletResponse(), metodo, null);
    }

    @Test
    void erroLiberaAVagaUmaUnicaVez() throws Exception {
        var limite = new LimiteCadastroPublico(1);
        var metodo = cadastro();
        var req = new MockHttpServletRequest();
        var res = new MockHttpServletResponse();
        assertTrue(limite.preHandle(req, res, metodo));
        limite.afterCompletion(req, res, metodo, new IllegalArgumentException());
        limite.afterCompletion(req, res, metodo, null);
        var outra = new MockHttpServletRequest();
        assertTrue(limite.preHandle(outra, res, metodo));
        assertFalse(limite.preHandle(new MockHttpServletRequest(), res, metodo));
        limite.afterCompletion(outra, res, metodo, null);
    }

    @Test
    void outrosHandlersNaoConsomemVagasELimitesInvalidosFalhamCedo() throws Exception {
        var limite = new LimiteCadastroPublico(1);
        assertTrue(limite.preHandle(new MockHttpServletRequest(), new MockHttpServletResponse(), new Object()));
        assertThrows(IllegalArgumentException.class, () -> new LimiteCadastroPublico(0));
        assertThrows(IllegalArgumentException.class, () -> new LimiteCadastroPublico(17));
    }
}

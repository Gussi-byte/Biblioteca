package com.library.demo.compartilhado.unitario;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockHttpServletRequest;
import com.library.demo.compartilhado.web.ContextoErroHttp;
import com.library.demo.compartilhado.web.DiagnosticoConflitoDados;

/** Cada classificação deve descrever somente a falha atual, preservando a correlação HTTP. */
class ContextoErroHttpTest {
    @Test
    void recusaSemExcecaoNaoHerdaOrigemPilhaOuDiagnosticoAnterior() {
        var req = requisicaoComConflito();
        String id = ContextoErroHttp.identificar(req);
        assertNotNull(req.getAttribute(ContextoErroHttp.ORIGEM));
        assertNotNull(req.getAttribute(ContextoErroHttp.PILHA));

        ContextoErroHttp.classificar(req, "ACESSO_NEGADO", null);

        assertEquals("ACESSO_NEGADO", req.getAttribute(ContextoErroHttp.CODIGO));
        assertNull(req.getAttribute(ContextoErroHttp.ORIGEM));
        assertNull(req.getAttribute(ContextoErroHttp.PILHA));
        assertNull(req.getAttribute(ContextoErroHttp.DIAGNOSTICO_DADOS));
        assertEquals(id, ContextoErroHttp.identificar(req));
    }

    @Test
    void excecaoNovaSubstituiAOrigemSemManterADescricaoDoConflito() {
        var req = requisicaoComConflito();
        ContextoErroHttp.classificar(req, "FALHA_INTERNA", new IllegalStateException("não copiar"));
        assertEquals(IllegalStateException.class.getName(), req.getAttribute(ContextoErroHttp.ORIGEM));
        assertNull(req.getAttribute(ContextoErroHttp.DIAGNOSTICO_DADOS));
    }

    @Test
    void conflitoSemCausaNaoReutilizaSQLStateAnterior() {
        var req = requisicaoComConflito();
        assertEquals(DiagnosticoConflitoDados.VERIFICACAO, req.getAttribute(ContextoErroHttp.DIAGNOSTICO_DADOS));
        ContextoErroHttp.classificar(req, "CONFLITO_DADOS", null);
        assertEquals(DiagnosticoConflitoDados.NAO_CLASSIFICADO, req.getAttribute(ContextoErroHttp.DIAGNOSTICO_DADOS));
        assertNull(req.getAttribute(ContextoErroHttp.ORIGEM));
        assertNull(req.getAttribute(ContextoErroHttp.PILHA));
    }

    private MockHttpServletRequest requisicaoComConflito() {
        var req = new MockHttpServletRequest();
        ContextoErroHttp.classificar(req, "CONFLITO_DADOS",
                new DataIntegrityViolationException("não copiar", new SQLException("não copiar", "23514")));
        return req;
    }
}

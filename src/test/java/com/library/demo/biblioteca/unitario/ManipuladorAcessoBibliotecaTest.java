package com.library.demo.biblioteca.unitario;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Objects;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.library.demo.biblioteca.dominio.ExcecaoAcessoBiblioteca;
import com.library.demo.biblioteca.web.controller.ManipuladorAcessoBiblioteca;
import com.library.demo.compartilhado.web.ManipuladorExcecoesApi;

/** Confere a resposta 403 padronizada quando o vínculo institucional não permite a operação. */
class ManipuladorAcessoBibliotecaTest {
    @Test
    void recusaInstitucionalDeveResponder403PadronizadoSemExporDetalhesInternos() {
        // A mensagem interna serve de marcador: ela não pode aparecer na resposta.
        var manipulador = new ManipuladorAcessoBiblioteca(new ManipuladorExcecoesApi());

        var resposta = manipulador.acessoInstitucionalNegado(new ExcecaoAcessoBiblioteca("detalhe-interno-canario"));

        // A pessoa recebe uma recusa de acesso, não uma falha inesperada do servidor.
        assertEquals(HttpStatus.FORBIDDEN, resposta.getStatusCode());
        var corpo = Objects.requireNonNull(resposta.getBody());
        assertEquals("ACESSO_BIBLIOTECA_NEGADO", Objects.requireNonNull(corpo.getProperties()).get("codigo"));
        assertEquals("A conta não possui acesso ativo à biblioteca selecionada.", corpo.getDetail());
        assertFalse(corpo.toString().contains("detalhe-interno-canario"));
        // Preserva o identificador de rastreio e impede cache da resposta privada.
        assertEquals("no-store", resposta.getHeaders().getCacheControl());
        assertNotNull(resposta.getHeaders().getFirst("X-Request-Id"));
    }
}

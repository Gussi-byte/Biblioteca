package com.library.demo.compartilhado;

import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.http.converter.HttpMessageNotReadableException;
import com.library.demo.compartilhado.web.CorpoHttpLimitado;

/** Preserva pedidos válidos e rejeita corpos grandes antes de alocar ou converter todo o conteúdo. */
class CorpoHttpLimitadoTest {
    @Test void preservaCorpoNoLimiteEHeadersSemContentLength() throws Exception {
        var entrada = new MockHttpInputMessage("abc".getBytes(StandardCharsets.UTF_8));
        entrada.getHeaders().add("Content-Type", "application/json");
        var retorno = CorpoHttpLimitado.ler(entrada, 3, "Acima do limite");
        assertSame(entrada.getHeaders(), retorno.getHeaders());
        assertEquals("abc", new String(retorno.getBody().readAllBytes(), StandardCharsets.UTF_8));
    }
    @Test void limitaBytesNaoCaracteresENaoLeOCorpoCompleto() {
        var fluxo = new ByteArrayInputStream("á".repeat(10000).getBytes(StandardCharsets.UTF_8));
        var entrada = new MockHttpInputMessage(fluxo);
        assertThrows(HttpMessageNotReadableException.class, () -> CorpoHttpLimitado.ler(entrada, 1024, "Acima do limite"));
        assertEquals(20000 - 1025, fluxo.available(), "Só é preciso ler o limite e mais um byte para recusar");
    }
    @Test void limiteInvalidoFalhaSemLerDados() {
        var entrada = new MockHttpInputMessage(new byte[0]);
        for (int limite : new int[]{0, -1, Integer.MAX_VALUE}) {
            assertThrows(IllegalArgumentException.class, () -> CorpoHttpLimitado.ler(entrada, limite, "Inválido"));
        }
    }
}

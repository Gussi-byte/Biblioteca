package com.library.demo.compartilhado.web;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageNotReadableException;

/** Limita bytes antes de desserializar JSON, inclusive sem Content-Length. */
public final class CorpoHttpLimitado {
    private CorpoHttpLimitado() {}
    public static HttpInputMessage ler(HttpInputMessage entrada, int maximo, String mensagem) throws IOException {
        if (maximo < 1 || maximo == Integer.MAX_VALUE) throw new IllegalArgumentException("Limite de corpo inválido.");
        byte[] dados = entrada.getBody().readNBytes(maximo + 1);
        if (dados.length > maximo) throw new HttpMessageNotReadableException(mensagem, entrada);
        return new HttpInputMessage() {
            public HttpHeaders getHeaders() { return entrada.getHeaders(); }
            public InputStream getBody() { return new ByteArrayInputStream(dados); }
        };
    }
}

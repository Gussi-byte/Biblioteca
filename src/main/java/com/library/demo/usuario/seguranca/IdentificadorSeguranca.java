package com.library.demo.usuario.seguranca;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;

/** Normaliza e resume identificadores sem expor os valores originais. */
final class IdentificadorSeguranca {

    private IdentificadorSeguranca() {
    }

    static String conta(String valor) {
        return valor == null ? "" : valor.strip().toLowerCase(Locale.ROOT);
    }

    static String origem(HttpServletRequest requisicao) {
        String origem = requisicao.getRemoteAddr();
        return origem == null || origem.isBlank() ? "desconhecida" : origem;
    }

    static String hash(String categoria, String valor) {
        try {
            MessageDigest resumo = MessageDigest.getInstance("SHA-256");
            byte[] bytes = resumo.digest((categoria + "\0" + valor)
                    .getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException erro) {
            throw new IllegalStateException("SHA-256 indisponível.", erro);
        }
    }
}

package com.library.demo.usuario.dominio;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Centraliza limites, validações simples e normalizações dos dados de usuário.
 * Manter essas regras em um único lugar evita divergências entre cadastro local,
 * cadastro pelo Google, validação HTTP e persistência.
 */
public final class RegrasUsuario {

    public static final int NOME_MINIMO = 2;
    public static final int NOME_MAXIMO = 80;
    public static final int EMAIL_MAXIMO = 150;
    public static final int SENHA_MINIMA = 8;
    public static final int SENHA_MAXIMA_BYTES_BCRYPT = 72;
    public static final int TELEFONE_MAXIMO = 25;
    public static final String TELEFONE_REGEX =
            "^\\s*$|^\\(?[0-9]{2}\\)?[\\s-]?[0-9]{4,5}-?[0-9]{4}$";

    private static final Pattern EMAIL_VALIDO = Pattern.compile(
            "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern ESPACOS_REPETIDOS = Pattern.compile("\\s+");
    private static final Pattern CARACTERES_NAO_NUMERICOS = Pattern.compile("\\D");

    private RegrasUsuario() {
    }

    public static String normalizarNome(String nome) {
        return nome == null
                ? null
                : ESPACOS_REPETIDOS.matcher(nome.trim()).replaceAll(" ");
    }

    public static String normalizarEmail(String email) {
        return email == null
                ? null
                : email.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizarTelefone(String telefone) {
        if (telefone == null || telefone.isBlank()) {
            return null;
        }

        return CARACTERES_NAO_NUMERICOS.matcher(telefone).replaceAll("");
    }

    public static boolean emailValido(String email) {
        return email != null
                && email.length() <= EMAIL_MAXIMO
                && EMAIL_VALIDO.matcher(email).matches();
    }

    public static boolean telefoneValido(String telefone) {
        String normalizado = normalizarTelefone(telefone);
        return normalizado == null
                || normalizado.length() == 10
                || normalizado.length() == 11;
    }

    public static boolean senhaCompativelComBcrypt(String senha) {
        return senha != null
                && senha.getBytes(StandardCharsets.UTF_8).length
                        <= SENHA_MAXIMA_BYTES_BCRYPT;
    }

    public static String limitar(String valor, int tamanhoMaximo) {
        return valor.length() <= tamanhoMaximo
                ? valor
                : valor.substring(0, tamanhoMaximo).trim();
    }
}

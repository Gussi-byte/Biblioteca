package com.library.demo.usuario.dominio;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber.PhoneNumber;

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
    public static final String NOME_SEGURO_REGEX = "^[^<>\\p{Cc}\\p{Cf}]+$";
    public static final String TELEFONE_REGEX =
            "^\\s*$|^\\+?[0-9()\\s-]{10,25}$";

    private static final Pattern EMAIL_VALIDO = Pattern.compile(
            "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern ESPACOS_REPETIDOS = Pattern.compile("\\s+");
    private static final Pattern NOME_SEGURO = Pattern.compile(NOME_SEGURO_REGEX);
    private static final Pattern CARACTERES_NOME_PROIBIDOS = Pattern.compile(
            "[<>\\p{Cc}\\p{Cf}]");
    private static final Pattern CARACTERES_NAO_NUMERICOS = Pattern.compile("\\D");
    private static final PhoneNumberUtil TELEFONES = PhoneNumberUtil.getInstance();
    private static final String REGIAO_BRASIL = "BR";

    private RegrasUsuario() {
    }

    public static String normalizarNome(String nome) {
        return nome == null
                ? null
                : ESPACOS_REPETIDOS.matcher(nome.trim()).replaceAll(" ");
    }

    public static boolean nomeValido(String nome) {
        String normalizado = normalizarNome(nome);
        return normalizado != null
                && normalizado.length() >= NOME_MINIMO
                && normalizado.length() <= NOME_MAXIMO
                && NOME_SEGURO.matcher(normalizado).matches();
    }

    /**
     * Nomes recebidos de um provedor confiavel ainda sao dados externos.
     * Remove somente markup e controles; pontuacao humana continua permitida.
     */
    public static String sanitizarNomeExterno(String nome) {
        if (nome == null) {
            return null;
        }
        return normalizarNome(
                CARACTERES_NOME_PROIBIDOS.matcher(nome).replaceAll(" "));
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

        try {
            PhoneNumber numero = TELEFONES.parse(telefone, REGIAO_BRASIL);
            if (TELEFONES.isValidNumberForRegion(numero, REGIAO_BRASIL)) {
                return TELEFONES.format(
                        numero,
                        PhoneNumberUtil.PhoneNumberFormat.E164);
            }
        } catch (NumberParseException excecao) {
            // O servico emitira a mensagem de validacao usando telefoneValido.
        }

        return CARACTERES_NAO_NUMERICOS.matcher(telefone).replaceAll("");
    }

    public static boolean emailValido(String email) {
        return email != null
                && email.length() <= EMAIL_MAXIMO
                && EMAIL_VALIDO.matcher(email).matches();
    }

    public static boolean telefoneValido(String telefone) {
        if (telefone == null || telefone.isBlank()) {
            return true;
        }

        try {
            PhoneNumber numero = TELEFONES.parse(telefone, REGIAO_BRASIL);
            return TELEFONES.isValidNumberForRegion(numero, REGIAO_BRASIL);
        } catch (NumberParseException excecao) {
            return false;
        }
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

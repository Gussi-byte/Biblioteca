package com.library.demo.usuario.seguranca;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.library.demo.configuracao.PropriedadesRememberMe;

import jakarta.servlet.http.HttpServletRequest;
import com.library.demo.compartilhado.web.ContextoErroHttp;

/** Eventos de autenticação sem senha, token, cookie, e-mail ou IP em texto. */
@Component
public class RegistroEventosSeguranca {

    private static final Logger AUDITORIA =
            LoggerFactory.getLogger("SEGURANCA_AUDITORIA");
    private static final String ALGORITMO = "HmacSHA256";

    private final byte[] chaveAuditoria;

    public RegistroEventosSeguranca(PropriedadesRememberMe propriedades) {
        this.chaveAuditoria = propriedades.getChave()
                .getBytes(StandardCharsets.UTF_8);
    }

    public void loginFalhou(HttpServletRequest requisicao, String conta) {
        registrar("AUTH_FAILURE", "NEGADO", requisicao, conta, null);
    }

    public void loginBloqueado(
            HttpServletRequest requisicao,
            String conta,
            long segundos) {
        registrar("AUTH_THROTTLED", "BLOQUEADO", requisicao, conta, segundos);
    }

    public void loginConcluido(HttpServletRequest requisicao, String conta) {
        registrar("AUTH_SUCCESS", "SUCESSO", requisicao, conta, null);
    }

    private void registrar(
            String evento,
            String resultado,
            HttpServletRequest requisicao,
            String conta,
            Long segundos) {
        ContextoErroHttp.classificar(requisicao, evento, null);
        String correlacao = ContextoErroHttp.identificar(requisicao);
        String identidade = pseudonimo(
                "conta",
                IdentificadorSeguranca.conta(conta));
        String origem = pseudonimo(
                "origem",
                IdentificadorSeguranca.origem(requisicao));
        if (segundos == null) {
            AUDITORIA.info(
                    "evento={} resultado={} correlacao={} identidade={} origem={} rota=/login",
                    evento,
                    resultado,
                    correlacao,
                    identidade,
                    origem);
            return;
        }
        AUDITORIA.warn(
                "evento={} resultado={} correlacao={} identidade={} origem={} rota=/login retry_after_s={}",
                evento,
                resultado,
                correlacao,
                identidade,
                origem,
                segundos);
    }

    private String pseudonimo(String categoria, String valor) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(new SecretKeySpec(chaveAuditoria, ALGORITMO));
            byte[] resumo = mac.doFinal((categoria + "\0" + valor)
                    .getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumo, 0, 8);
        } catch (GeneralSecurityException erro) {
            throw new IllegalStateException(
                    "Não foi possível pseudonimizar o evento de segurança.",
                    erro);
        }
    }
}

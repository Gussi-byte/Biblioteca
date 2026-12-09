package com.library.demo.compartilhado.web;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;

/** Contrato de correlação HTTP independente dos módulos de negócio. */
public final class ContextoErroHttp {
    public static final String ID = ContextoErroHttp.class.getName() + ".id";
    public static final String CODIGO = ContextoErroHttp.class.getName() + ".codigo";
    public static final String ORIGEM = ContextoErroHttp.class.getName() + ".origem";
    public static final String DIAGNOSTICO_DADOS = ContextoErroHttp.class.getName() + ".diagnosticoDados";
    public static final String PILHA = ContextoErroHttp.class.getName() + ".pilha";

    private ContextoErroHttp() { }

    public static String identificar(HttpServletRequest requisicao) {
        if (requisicao.getAttribute(ID) instanceof String id) return id;
        String id = UUID.randomUUID().toString();
        requisicao.setAttribute(ID, id);
        return id;
    }

    public static void classificar(HttpServletRequest requisicao, String codigo, Throwable erro) {
        requisicao.setAttribute(CODIGO, codigo);
        // Uma reclassificação não deve herdar a causa ou a pilha da falha anterior.
        requisicao.removeAttribute(ORIGEM);
        requisicao.removeAttribute(PILHA);
        requisicao.removeAttribute(DIAGNOSTICO_DADOS);
        if ("CONFLITO_DADOS".equals(codigo)) {
            requisicao.setAttribute(DIAGNOSTICO_DADOS, DiagnosticoConflitoDados.classificar(erro));
        }
        if (erro != null) {
            requisicao.setAttribute(ORIGEM, erro.getClass().getName());
            // Não serializar mensagens ou causas; o diagnóstico acima usa apenas SQLStates permitidos.
            List<String> pilha = Arrays.stream(erro.getStackTrace())
                    .filter(item -> item.getClassName().startsWith("com.library.demo."))
                    .limit(10).map(item -> item.getClassName() + "." + item.getMethodName()
                            + ":" + item.getLineNumber()).toList();
            requisicao.setAttribute(PILHA, pilha);
        }
    }
}

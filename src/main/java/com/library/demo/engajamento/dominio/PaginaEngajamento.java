package com.library.demo.engajamento.dominio;

import java.util.Arrays;
import java.util.Optional;

/** Catálogo fechado: nunca armazena URL, busca, identificador de obra ou dado de formulário. */
public enum PaginaEngajamento {
    PORTAL_INICIO("portal-inicio", "portal/inicio"),
    PORTAL_GALERIA("portal-galeria", "portal/bibliotecas/galeria"),
    PORTAL_CRIAR_BIBLIOTECA("portal-criar-biblioteca", "portal/bibliotecas/criar"),
    PORTAL_SUPORTE("portal-suporte", "portal/suporte/pagina"),
    PORTAL_LOGIN("portal-login", "portal/autenticacao/login"),
    PORTAL_CADASTRO("portal-cadastro", "portal/autenticacao/cadastro"),
    PORTAL_ADMINISTRACAO("portal-administracao", "portal/administracao/inicio"),
    PORTAL_RELATORIOS("portal-relatorios", "portal/administracao/relatorios"),
    PORTAL_LOGS("portal-logs", "portal/administracao/logs"),
    BIBLIOTECA_INICIO("biblioteca-inicio", "biblioteca/inicio"),
    BIBLIOTECA_ACERVO("biblioteca-acervo", "biblioteca/acervo/catalogo"),
    BIBLIOTECA_ESTANTE("biblioteca-estante", "biblioteca/acervo/estante"),
    BIBLIOTECA_PERFIL("biblioteca-perfil", "biblioteca/usuario/perfil/pagina"),
    BIBLIOTECA_EMPRESTIMOS("biblioteca-emprestimos", "biblioteca/circulacao/emprestimos"),
    BIBLIOTECA_USUARIOS("biblioteca-usuarios", "biblioteca/usuario/gestao"),
    BIBLIOTECA_REPOSITORIO("biblioteca-repositorio", "biblioteca/acervo/administracao/repositorio");

    private final String codigo;
    private final String template;
    PaginaEngajamento(String codigo, String template) { this.codigo = codigo; this.template = template; }
    public String codigo() { return codigo; }
    public boolean biblioteca() { return codigo.startsWith("biblioteca-"); }
    public static Optional<PaginaEngajamento> porTemplate(String template) {
        return Arrays.stream(values()).filter(p -> p.template.equals(template)).findFirst();
    }
    public static Optional<PaginaEngajamento> porCodigo(String codigo) {
        return Arrays.stream(values()).filter(p -> p.codigo.equals(codigo)).findFirst();
    }
}

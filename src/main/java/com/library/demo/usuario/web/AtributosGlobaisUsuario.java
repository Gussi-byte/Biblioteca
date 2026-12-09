package com.library.demo.usuario.web;

import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;
import com.library.demo.usuario.aplicacao.PreferenciaTemaPortalService;
import jakarta.servlet.http.HttpServletRequest;

/** Disponibiliza o usuário logado para todos os templates renderizados. */
@ControllerAdvice
public class AtributosGlobaisUsuario {
    private static final java.util.Set<String> PAGINAS_PORTAL = java.util.Set.of(
            "/", "/portal", "/portal/bibliotecas", "/portal/bibliotecas/criar", "/portal/suporte", "/login", "/cadastro",
            "/portal/administracao", "/portal/administracao/relatorios", "/portal/administracao/logs");

    private final FachadaUsuarioAutenticado usuarioAutenticado;
    private final AcessoAdministrativoPortal acessoPortal;
    private final PreferenciaTemaPortalService temas;

    public AtributosGlobaisUsuario(FachadaUsuarioAutenticado usuarioAutenticado,
            AcessoAdministrativoPortal acessoPortal, PreferenciaTemaPortalService temas) {
        this.usuarioAutenticado = usuarioAutenticado;
        this.acessoPortal = acessoPortal;
        this.temas = temas;
    }

    @ModelAttribute
    public void adicionarAtributos(Authentication autenticacao, Model modelo, HttpServletRequest requisicao) {
        Usuario conta = usuarioAutenticado.localizar(autenticacao).orElse(null);
        modelo.addAttribute("usuarioLogado", conta);
        modelo.addAttribute("administradorPortal", acessoPortal.permitido(conta));
        String rota = requisicao.getRequestURI().substring(requisicao.getContextPath().length());
        if (conta != null && !rota.startsWith("/api/")) {
            modelo.addAttribute("contextoNavegacao", com.library.demo.usuario.seguranca.ContextoNavegacao
                    .daRequisicao(requisicao));
        }
        if (conta != null && Boolean.TRUE.equals(conta.getAtivo())
                && PAGINAS_PORTAL.contains(rota)) {
            modelo.addAttribute("temaPortalConta", temas.consultar(conta));
        }
    }
}

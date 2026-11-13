package com.library.demo.usuario.web;

import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;

/** Disponibiliza o usuário logado para todos os templates renderizados. */
@ControllerAdvice
public class AtributosGlobaisUsuario {

    private final FachadaUsuarioAutenticado usuarioAutenticado;
    private final AcessoAdministrativoPortal acessoPortal;

    public AtributosGlobaisUsuario(FachadaUsuarioAutenticado usuarioAutenticado,
            AcessoAdministrativoPortal acessoPortal) {
        this.usuarioAutenticado = usuarioAutenticado;
        this.acessoPortal = acessoPortal;
    }

    @ModelAttribute
    public void adicionarAtributos(Authentication autenticacao, Model modelo) {
        Usuario conta = usuarioAutenticado.localizar(autenticacao).orElse(null);
        modelo.addAttribute("usuarioLogado", conta);
        modelo.addAttribute("administradorPortal", acessoPortal.permitido(conta));
    }
}

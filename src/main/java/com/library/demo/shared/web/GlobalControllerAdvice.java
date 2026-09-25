package com.library.demo.shared.web;

import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.security.UsuarioAutenticadoFacade;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Disponibiliza o usuário logado para todos os templates renderizados. */
@ControllerAdvice
public class GlobalControllerAdvice {

    private final UsuarioAutenticadoFacade usuarioAutenticado;

    public GlobalControllerAdvice(UsuarioAutenticadoFacade usuarioAutenticado) {
        this.usuarioAutenticado = usuarioAutenticado;
    }

    @ModelAttribute("usuarioLogado")
    public Usuario adicionarUsuarioLogado(Authentication authentication) {
        return usuarioAutenticado.localizar(authentication)
                .orElse(null);
    }
}

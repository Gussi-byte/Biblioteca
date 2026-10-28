package com.library.demo.compartilhado.web;

import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Disponibiliza o usuário logado para todos os templates renderizados. */
@ControllerAdvice
public class AtributosGlobaisUsuario {

    private final FachadaUsuarioAutenticado usuarioAutenticado;

    public AtributosGlobaisUsuario(FachadaUsuarioAutenticado usuarioAutenticado) {
        this.usuarioAutenticado = usuarioAutenticado;
    }

    @ModelAttribute("usuarioLogado")
    public Usuario adicionarUsuarioLogado(Authentication authentication) {
        return usuarioAutenticado.localizar(authentication)
                .orElse(null);
    }
}

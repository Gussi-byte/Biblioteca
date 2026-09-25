package com.library.demo.usuario.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.security.GoogleOAuthSession;
import com.library.demo.usuario.security.UsuarioAutenticadoFacade;

import jakarta.servlet.http.HttpSession;

/**
 * Inicia os três contextos do OAuth Google — login, cadastro e vínculo — antes
 * de redirecionar para o provedor.
 */
@Controller
@RequestMapping("/conta/google")
public class GoogleAccountController {

    private final UsuarioAutenticadoFacade usuarioAutenticado;

    public GoogleAccountController(UsuarioAutenticadoFacade usuarioAutenticado) {
        this.usuarioAutenticado = usuarioAutenticado;
    }

    @PostMapping("/entrar")
    public String iniciarLogin(HttpSession session) {
        GoogleOAuthSession.iniciarLogin(session);
        return "redirect:/oauth2/authorization/google";
    }

    @PostMapping("/cadastrar")
    public String iniciarCadastro(HttpSession session) {
        GoogleOAuthSession.iniciarCadastro(session);
        return "redirect:/oauth2/authorization/google";
    }

    @PostMapping("/vincular")
    public String iniciarVinculo(HttpSession session) {
        Usuario usuario = usuarioAutenticado.obter();
        GoogleOAuthSession.iniciarVinculo(session, usuario.getId());
        return "redirect:/oauth2/authorization/google";
    }
}

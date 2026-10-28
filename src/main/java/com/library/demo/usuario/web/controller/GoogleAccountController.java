package com.library.demo.usuario.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import com.library.demo.usuario.seguranca.SessaoOAuthGoogle;

import jakarta.servlet.http.HttpSession;

/**
 * Inicia os três contextos do OAuth Google — login, cadastro e vínculo — antes
 * de redirecionar para o provedor.
 */
@Controller
@RequestMapping("/conta/google")
public class GoogleAccountController {

    private final FachadaUsuarioAutenticado usuarioAutenticado;

    public GoogleAccountController(FachadaUsuarioAutenticado usuarioAutenticado) {
        this.usuarioAutenticado = usuarioAutenticado;
    }

    @PostMapping("/entrar")
    public String iniciarLogin(HttpSession sessao) {
        SessaoOAuthGoogle.iniciarLogin(sessao);
        return "redirect:/oauth2/authorization/google";
    }

    @PostMapping("/cadastrar")
    public String iniciarCadastro(HttpSession sessao) {
        SessaoOAuthGoogle.iniciarCadastro(sessao);
        return "redirect:/oauth2/authorization/google";
    }

    @PostMapping("/vincular")
    public String iniciarVinculo(HttpSession sessao) {
        Usuario usuario = usuarioAutenticado.obter();
        SessaoOAuthGoogle.iniciarVinculo(sessao, usuario.getId());
        return "redirect:/oauth2/authorization/google";
    }
}

package com.library.demo.usuario.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.repository.UsuarioRepository;

@Component
public class UsuarioAutenticadoFacade {

    private final UsuarioRepository usuarioRepository;

    public UsuarioAutenticadoFacade(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Usuario obter() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new IllegalStateException("Não existe usuário autenticado na sessão atual.");
        }

        return usuarioRepository
                .findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new IllegalStateException(
                        "O usuário autenticado não foi encontrado no banco de dados."
                ));
    }
}

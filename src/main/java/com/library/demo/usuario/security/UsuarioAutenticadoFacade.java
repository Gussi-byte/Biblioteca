package com.library.demo.usuario.security;

import java.util.Optional;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.repository.UsuarioRepository;

/**
 * Ponto único para resolver a identidade do Spring Security em uma entidade
 * local, evitando repetir essa lógica nos controllers.
 */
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

        return localizar(authentication)
                .orElseThrow(() -> new IllegalStateException(
                        "Não existe usuário autenticado válido na sessão atual."
                ));
    }

    public Optional<Usuario> localizar(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }

        return usuarioRepository.findByIdentidade(authentication.getName());
    }

    /** Mantém a sessão local válida quando o próprio usuário troca o e-mail. */
    public void atualizarIdentidadeLocal(
            String emailAnterior,
            String novoEmail) {
        Authentication atual = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (!(atual instanceof UsernamePasswordAuthenticationToken)
                || emailAnterior == null
                || novoEmail == null
                || !atual.getName().equalsIgnoreCase(emailAnterior)
                || emailAnterior.equalsIgnoreCase(novoEmail)) {
            return;
        }

        UsernamePasswordAuthenticationToken atualizado =
                new UsernamePasswordAuthenticationToken(
                        novoEmail,
                        atual.getCredentials(),
                        atual.getAuthorities());
        atualizado.setDetails(atual.getDetails());
        SecurityContextHolder.getContext().setAuthentication(atualizado);
    }
}

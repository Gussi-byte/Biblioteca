package com.library.demo.usuario.seguranca;

import java.util.Optional;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/**
 * Ponto único para resolver a identidade do Spring Security em uma entidade
 * local, evitando repetir essa lógica nos controllers.
 */
@Component
public class FachadaUsuarioAutenticado {

    private final UsuarioRepository repositorioUsuario;

    public FachadaUsuarioAutenticado(UsuarioRepository repositorioUsuario) {
        this.repositorioUsuario = repositorioUsuario;
    }

    public Usuario obter() {
        Authentication autenticacao = SecurityContextHolder
                .getContext()
                .getAuthentication();

        return localizar(autenticacao)
                .orElseThrow(() -> new IllegalStateException(
                        "Não existe usuário autenticado válido na sessão atual."
                ));
    }

    public Optional<Usuario> localizar(Authentication autenticacao) {
        if (autenticacao == null
                || !autenticacao.isAuthenticated()
                || autenticacao instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }

        return repositorioUsuario.findByIdentidade(autenticacao.getName());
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

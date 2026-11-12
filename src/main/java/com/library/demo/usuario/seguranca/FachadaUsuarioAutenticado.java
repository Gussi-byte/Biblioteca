package com.library.demo.usuario.seguranca;

import java.util.List;
import java.util.Optional;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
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

    /** Atualiza a autorização da sessão após a troca de biblioteca no portal. */
    public void atualizarPerfilInstitucional(
            Authentication autenticacao,
            VinculoUsuarioBiblioteca vinculo) {
        if (autenticacao == null || vinculo == null) {
            throw new IllegalArgumentException(
                    "A autenticação e o vínculo institucional são obrigatórios.");
        }

        String papel = Boolean.TRUE.equals(vinculo.getAtivo())
                ? vinculo.getPerfil().name()
                : "SUSPENSO";
        var atualizada = new UsernamePasswordAuthenticationToken(
                autenticacao.getPrincipal(),
                autenticacao.getCredentials(),
                List.of(new SimpleGrantedAuthority("ROLE_" + papel)));
        atualizada.setDetails(autenticacao.getDetails());
        SecurityContextHolder.getContext().setAuthentication(atualizada);
    }

    /** Retira cargos institucionais ao voltar ao portal sem invalidar a sessão. */
    public void atualizarAutorizacaoPortal(Authentication autenticacao) {
        if (localizar(autenticacao).isEmpty()) {
            throw new IllegalStateException("Não existe conta autenticada válida.");
        }
        var atualizada = new UsernamePasswordAuthenticationToken(
                autenticacao.getPrincipal(), autenticacao.getCredentials(),
                List.of(new SimpleGrantedAuthority("ROLE_PORTAL")));
        atualizada.setDetails(autenticacao.getDetails());
        SecurityContextHolder.getContext().setAuthentication(atualizada);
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

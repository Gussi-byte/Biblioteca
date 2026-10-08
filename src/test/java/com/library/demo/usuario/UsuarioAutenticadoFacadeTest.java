package com.library.demo.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.repository.UsuarioRepository;
import com.library.demo.usuario.security.UsuarioAutenticadoFacade;

class UsuarioAutenticadoFacadeTest {

    @Test
    void repositorioDeveResolverEmailOuGoogleSubjectPeloMesmoContrato() {
        UsuarioRepository usuarios = mock(
                UsuarioRepository.class, Answers.CALLS_REAL_METHODS);
        Usuario usuario = new Usuario();
        usuario.setGoogleSubject("google-123");

        when(usuarios.findByEmailIgnoreCase("google-123"))
                .thenReturn(Optional.empty());
        when(usuarios.findByGoogleSubject("google-123"))
                .thenReturn(Optional.of(usuario));

        assertEquals(usuario,
                usuarios.findByIdentidade("google-123").orElseThrow());
    }

    @Test
    void facadeDeveIgnorarAutenticacaoAnonima() {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        UsuarioAutenticadoFacade facade = new UsuarioAutenticadoFacade(usuarios);
        AnonymousAuthenticationToken anonimo = new AnonymousAuthenticationToken(
                "teste", "anonymousUser", List.of(() -> "ROLE_ANONYMOUS"));

        assertTrue(facade.localizar(anonimo).isEmpty());
    }

    @Test
    void facadeDeveLocalizarUsuarioAutenticado() {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        UsuarioAutenticadoFacade facade = new UsuarioAutenticadoFacade(usuarios);
        Usuario usuario = new Usuario();
        var autenticacao = UsernamePasswordAuthenticationToken.authenticated(
                "leitor@example.com", "senha", List.of());

        when(usuarios.findByIdentidade("leitor@example.com"))
                .thenReturn(Optional.of(usuario));

        assertEquals(usuario, facade.localizar(autenticacao).orElseThrow());
    }

    @Test
    void deveAtualizarIdentidadeDaSessaoDepoisDaTrocaDeEmail() {
        UsuarioAutenticadoFacade facade = new UsuarioAutenticadoFacade(
                mock(UsuarioRepository.class));
        var autenticacao = UsernamePasswordAuthenticationToken.authenticated(
                "antigo@example.com", null, List.of(() -> "ROLE_LEITOR"));
        SecurityContextHolder.getContext().setAuthentication(autenticacao);

        try {
            facade.atualizarIdentidadeLocal(
                    "antigo@example.com", "novo@example.com");

            assertEquals(
                    "novo@example.com",
                    SecurityContextHolder.getContext()
                            .getAuthentication()
                            .getName());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}

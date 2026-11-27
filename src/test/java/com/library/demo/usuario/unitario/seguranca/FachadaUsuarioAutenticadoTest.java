package com.library.demo.usuario.unitario.seguranca;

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

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

/**
 * Confere a resolução da conta autenticada e a atualização da identidade da
 * sessão.
 */
class FachadaUsuarioAutenticadoTest {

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
        void fachadaDeveIgnorarAutenticacaoAnonima() {
                UsuarioRepository usuarios = mock(UsuarioRepository.class);
                FachadaUsuarioAutenticado fachada = new FachadaUsuarioAutenticado(usuarios);
                AnonymousAuthenticationToken anonimo = new AnonymousAuthenticationToken(
                                "teste", "anonymousUser", List.of(() -> "ROLE_ANONYMOUS"));

                assertTrue(fachada.localizar(anonimo).isEmpty());
        }

        @Test
        void fachadaDeveLocalizarUsuarioAutenticado() {
                UsuarioRepository usuarios = mock(UsuarioRepository.class);
                FachadaUsuarioAutenticado fachada = new FachadaUsuarioAutenticado(usuarios);
                Usuario usuario = new Usuario();
                var autenticacao = UsernamePasswordAuthenticationToken.authenticated(
                                "leitor@example.com", "senha", List.of());

                when(usuarios.findByIdentidade("leitor@example.com"))
                                .thenReturn(Optional.of(usuario));

                assertEquals(usuario, fachada.localizar(autenticacao).orElseThrow());
        }

        @Test
        void deveAtualizarIdentidadeDaSessaoDepoisDaTrocaDeEmail() {
                FachadaUsuarioAutenticado fachada = new FachadaUsuarioAutenticado(
                                mock(UsuarioRepository.class));
                var autenticacao = UsernamePasswordAuthenticationToken.authenticated(
                                "antigo@example.com", null, List.of(() -> "ROLE_LEITOR"));
                SecurityContextHolder.getContext().setAuthentication(autenticacao);

                try {
                        fachada.atualizarIdentidadeLocal(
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

        @Test
        void deveAtualizarPerfilAoTrocarDeBibliotecaNoPortal() {
                FachadaUsuarioAutenticado fachada = new FachadaUsuarioAutenticado(
                                mock(UsuarioRepository.class));
                VinculoUsuarioBiblioteca vinculo = mock(VinculoUsuarioBiblioteca.class);
                var autenticacao = UsernamePasswordAuthenticationToken.authenticated(
                                "conta@portal.test",
                                null,
                                List.of(() -> "ROLE_ADMINISTRADOR"));
                when(vinculo.getAtivo()).thenReturn(true);
                when(vinculo.getPerfil()).thenReturn(PerfilUsuario.LEITOR);
                SecurityContextHolder.getContext().setAuthentication(autenticacao);

                try {
                        fachada.atualizarPerfilInstitucional(autenticacao, vinculo);

                        assertEquals(
                                        "ROLE_LEITOR",
                                        SecurityContextHolder.getContext()
                                                        .getAuthentication()
                                                        .getAuthorities()
                                                        .iterator()
                                                        .next()
                                                        .getAuthority());
                } finally {
                        SecurityContextHolder.clearContext();
                }
        }
}

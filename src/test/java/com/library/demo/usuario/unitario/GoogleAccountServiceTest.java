package com.library.demo.usuario.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.usuario.aplicacao.GoogleAccountService;

/**
 * Confere cadastro e vínculo Google sem promover perfis nem aceitar identidade
 * inválida.
 */
@ExtendWith(MockitoExtension.class)
class GoogleAccountServiceTest {

        @Mock
        private UsuarioRepository usuarios;

        @Mock
        private PasswordEncoder codificadorSenha;

        @Mock
        private ServicoVinculoBiblioteca servicoVinculo;

        @Mock
        private VinculoUsuarioBiblioteca vinculo;

        @InjectMocks
        private GoogleAccountService service;

        @BeforeEach
        void configurarVinculoInstitucional() {
                lenient().when(servicoVinculo.obterVinculoAtual(any()))
                                .thenReturn(vinculo);
                lenient().when(servicoVinculo.garantirVinculoAtual(any()))
                                .thenReturn(vinculo);
        }

        @Test
        void deveCriarNovoUsuarioGoogleComoLeitor() {
                when(usuarios.findByGoogleSubject("google-123"))
                                .thenReturn(Optional.empty());
                when(usuarios.findByEmailIgnoreCase("leitor@example.com"))
                                .thenReturn(Optional.empty());
                when(usuarios.existsByNomeUsuarioIgnoreCase("Leitor Exemplo"))
                                .thenReturn(false);
                when(codificadorSenha.encode(any(String.class)))
                                .thenReturn("senha-aleatoria-codificada");
                when(usuarios.save(any(Usuario.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));

                Usuario resultado = service.cadastrar(
                                "google-123",
                                "Leitor@Example.com",
                                true,
                                "Leitor Exemplo");

                assertEquals("leitor@example.com", resultado.getEmail());
                assertEquals("google-123", resultado.getGoogleSubject());
                assertEquals(PerfilUsuario.LEITOR, resultado.getPerfil());
                assertEquals(true, resultado.getAtivo());
                assertNotNull(resultado.getSenha());
                assertEquals("senha-aleatoria-codificada", resultado.getSenha());
                assertNull(resultado.getTelefone());
        }

        @Test
        void deveImportarFotoDoGoogleSemSobreporFotoPersonalizada() {
                Usuario existente = usuarioExistente(true);
                existente.setGoogleSubject("google-foto");
                existente.setFotoPerfilUrl("/uploads/perfis/1/pessoal.png");
                when(usuarios.findByGoogleSubject("google-foto"))
                                .thenReturn(Optional.of(existente));

                Usuario resultado = service.autenticar(
                                "google-foto",
                                "admin@example.com",
                                true,
                                "https://lh3.googleusercontent.com/avatar");

                assertEquals("https://lh3.googleusercontent.com/avatar",
                                resultado.getFotoGoogleUrl());
                assertEquals("/uploads/perfis/1/pessoal.png",
                                resultado.getFotoPerfilUrlResolvida());
        }

        @Test
        void contaLocalDeveIgnorarFotoGoogleResidualSemVinculo() {
                Usuario contaLocal = usuarioExistente(true);
                contaLocal.setGoogleSubject(null);
                contaLocal.setFotoGoogleUrl(
                                "https://lh3.googleusercontent.com/avatar-antigo");

                assertNull(contaLocal.getFotoPerfilUrlResolvida());
        }

        @Test
        void deveExigirLoginLocalAntesDeVincularContaExistente() {
                Usuario existente = usuarioExistente(true);
                existente.setPerfil(PerfilUsuario.ADMINISTRADOR);
                existente.setSenha("senha-ja-codificada");

                when(usuarios.findByGoogleSubject("google-456"))
                                .thenReturn(Optional.empty());
                when(usuarios.findByEmailIgnoreCase("admin@example.com"))
                                .thenReturn(Optional.of(existente));

                OAuth2AuthenticationException erro = assertThrows(
                                OAuth2AuthenticationException.class,
                                () -> service.autenticar(
                                                "google-456",
                                                "admin@example.com",
                                                true));

                assertEquals("google_vinculo_necessario",
                                erro.getError().getErrorCode());
                verify(usuarios, never()).save(any());
        }

        @Test
        void deveVincularAposLoginLocalSemAlterarPerfilOuSenha() {
                Usuario existente = usuarioExistente(true);
                existente.setId(10L);
                existente.setPerfil(PerfilUsuario.ADMINISTRADOR);
                existente.setSenha("senha-ja-codificada");

                when(usuarios.findById(10L)).thenReturn(Optional.of(existente));
                when(usuarios.findByGoogleSubject("google-456"))
                                .thenReturn(Optional.empty());
                when(usuarios.save(existente)).thenReturn(existente);

                Usuario resultado = service.vincular(
                                10L,
                                "google-456",
                                "admin@example.com",
                                true);

                assertSame(existente, resultado);
                assertEquals("google-456", resultado.getGoogleSubject());
                assertEquals(PerfilUsuario.ADMINISTRADOR, resultado.getPerfil());
                assertEquals("senha-ja-codificada", resultado.getSenha());
        }

        @Test
        void deveRecusarEmailNaoVerificado() {
                OAuth2AuthenticationException erro = assertThrows(
                                OAuth2AuthenticationException.class,
                                () -> service.autenticar(
                                                "google-789",
                                                "leitor@example.com",
                                                false));

                assertEquals("google_email_nao_verificado",
                                erro.getError().getErrorCode());
                verify(usuarios, never()).save(any());
        }

        @Test
        void deveRecusarUsuarioDesativadoJaVinculado() {
                Usuario desativado = usuarioExistente(false);
                desativado.setGoogleSubject("google-inativo");

                when(usuarios.findByGoogleSubject("google-inativo"))
                                .thenReturn(Optional.of(desativado));

                OAuth2AuthenticationException erro = assertThrows(
                                OAuth2AuthenticationException.class,
                                () -> service.autenticar(
                                                "google-inativo",
                                                "admin@example.com",
                                                true));

                assertEquals("usuario_desativado", erro.getError().getErrorCode());
                verify(usuarios, never()).save(any());
        }

        @Test
        void naoDeveCriarVinculoAoEntrarComContaGoogleCentral() {
                Usuario usuario = usuarioExistente(true);
                usuario.setGoogleSubject("google-sem-vinculo");
                when(usuarios.findByGoogleSubject("google-sem-vinculo"))
                                .thenReturn(Optional.of(usuario));

                Usuario resultado = service.autenticar(
                                "google-sem-vinculo",
                                "admin@example.com",
                                true);

                assertSame(usuario, resultado);
                verify(servicoVinculo, never()).garantirVinculoAtual(usuario);
        }

        @Test
        void deveRecusarGoogleSubjectVinculadoAOutroUsuario() {
                Usuario existente = usuarioExistente(true);
                existente.setId(10L);

                Usuario outroUsuario = usuarioExistente(true);
                outroUsuario.setId(20L);
                outroUsuario.setGoogleSubject("google-diferente");

                when(usuarios.findById(10L)).thenReturn(Optional.of(existente));
                when(usuarios.findByGoogleSubject("google-diferente"))
                                .thenReturn(Optional.of(outroUsuario));

                OAuth2AuthenticationException erro = assertThrows(
                                OAuth2AuthenticationException.class,
                                () -> service.vincular(
                                                10L,
                                                "google-diferente",
                                                "admin@example.com",
                                                true));

                assertEquals("google_conta_ja_vinculada",
                                erro.getError().getErrorCode());
                verify(usuarios, never()).save(any());
        }

        @Test
        void deveGerarNomeAlternativoQuandoNomeJaExistir() {
                when(usuarios.findByGoogleSubject("google-nome"))
                                .thenReturn(Optional.empty());
                when(usuarios.findByEmailIgnoreCase("outro@example.com"))
                                .thenReturn(Optional.empty());
                when(usuarios.existsByNomeUsuarioIgnoreCase("Nome Repetido"))
                                .thenReturn(true);
                when(usuarios.existsByNomeUsuarioIgnoreCase("Nome Repetido (2)"))
                                .thenReturn(false);
                when(codificadorSenha.encode(any(String.class)))
                                .thenReturn("senha-aleatoria-codificada");
                when(usuarios.save(any(Usuario.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));

                service.cadastrar(
                                "google-nome",
                                "outro@example.com",
                                true,
                                "Nome Repetido");

                ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
                verify(usuarios).save(captor.capture());
                assertEquals("Nome Repetido (2)", captor.getValue().getNomeUsuario());
        }

        @Test
        void loginGoogleNaoDeveCriarContaImplicitamente() {
                when(usuarios.findByGoogleSubject("google-novo"))
                                .thenReturn(Optional.empty());
                when(usuarios.findByEmailIgnoreCase("novo@example.com"))
                                .thenReturn(Optional.empty());

                OAuth2AuthenticationException erro = assertThrows(
                                OAuth2AuthenticationException.class,
                                () -> service.autenticar(
                                                "google-novo",
                                                "novo@example.com",
                                                true));

                assertEquals("google_cadastro_necessario",
                                erro.getError().getErrorCode());
                verify(usuarios, never()).save(any());
        }

        @Test
        void cadastroGoogleDeveRecusarEmailLocalJaExistente() {
                Usuario existente = usuarioExistente(true);

                when(usuarios.findByGoogleSubject("google-existente"))
                                .thenReturn(Optional.empty());
                when(usuarios.findByEmailIgnoreCase("admin@example.com"))
                                .thenReturn(Optional.of(existente));

                OAuth2AuthenticationException erro = assertThrows(
                                OAuth2AuthenticationException.class,
                                () -> service.cadastrar(
                                                "google-existente",
                                                "admin@example.com",
                                                true,
                                                "Administrador"));

                assertEquals("google_email_ja_cadastrado",
                                erro.getError().getErrorCode());
                verify(usuarios, never()).save(any());
        }

        private Usuario usuarioExistente(boolean ativo) {
                Usuario usuario = new Usuario();
                usuario.setEmail("admin@example.com");
                usuario.setNomeUsuario("Administrador");
                usuario.setPerfil(PerfilUsuario.ADMINISTRADOR);
                usuario.setAtivo(ativo);
                return usuario;
        }
}

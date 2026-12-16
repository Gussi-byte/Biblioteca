package com.library.demo.biblioteca.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.biblioteca.dominio.ExcecaoAcessoBiblioteca;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Confere a criação e a consulta de vínculos sem promover perfis nem reativar suspensões. */
@ExtendWith(MockitoExtension.class)
class ServicoVinculoBibliotecaTest {

    @Mock
    private VinculoUsuarioBibliotecaRepository vinculos;

    @Mock
    private ServicoBibliotecaAtual bibliotecaAtual;

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private Biblioteca biblioteca;

    private ServicoVinculoBiblioteca service;

    @BeforeEach
    void configurar() {
        service = new ServicoVinculoBiblioteca(vinculos, bibliotecaAtual, usuarios);
        when(bibliotecaAtual.obter()).thenReturn(biblioteca);
        when(biblioteca.getId()).thenReturn(7L);
        lenient().when(biblioteca.getVisibilidade()).thenReturn(com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca.PUBLICA);
        lenient().when(bibliotecaAtual.ehBibliotecaPadrao(biblioteca))
                .thenReturn(true);
    }

    @Test
    void deveCriarVinculoAusenteComPerfilCompativel() {
        Usuario usuario = usuario(12L, PerfilUsuario.BIBLIOTECARIO);
        when(vinculos.findByUsuarioIdAndBibliotecaId(12L, 7L))
                .thenReturn(Optional.empty());
        when(vinculos.save(any(VinculoUsuarioBiblioteca.class)))
                .thenAnswer(chamada -> chamada.getArgument(0));

        VinculoUsuarioBiblioteca resultado =
                service.garantirVinculoAtual(usuario);

        ArgumentCaptor<VinculoUsuarioBiblioteca> captor =
                ArgumentCaptor.forClass(VinculoUsuarioBiblioteca.class);
        verify(vinculos).save(captor.capture());
        assertSame(resultado, captor.getValue());
        assertSame(usuario, resultado.getUsuario());
        assertSame(biblioteca, resultado.getBiblioteca());
        assertEquals(PerfilUsuario.BIBLIOTECARIO, resultado.getPerfil());
    }

    @Test
    void naoDeveAlterarVinculoJaExistente() {
        Usuario usuario = usuario(12L, PerfilUsuario.ADMINISTRADOR);
        VinculoUsuarioBiblioteca existente = new VinculoUsuarioBiblioteca(
                usuario,
                biblioteca,
                PerfilUsuario.LEITOR);
        existente.desativar();
        when(vinculos.findByUsuarioIdAndBibliotecaId(12L, 7L))
                .thenReturn(Optional.of(existente));

        VinculoUsuarioBiblioteca resultado =
                service.garantirVinculoAtual(usuario);

        assertSame(existente, resultado);
        assertEquals(PerfilUsuario.LEITOR, resultado.getPerfil());
        verify(vinculos, never()).save(any());
    }

    @Test
    void deveCriarLeitorAoVincularContaAOutraBiblioteca() {
        Usuario usuario = usuario(12L, PerfilUsuario.ADMINISTRADOR);
        when(bibliotecaAtual.ehBibliotecaPadrao(biblioteca)).thenReturn(false);
        when(vinculos.findByUsuarioIdAndBibliotecaId(12L, 7L))
                .thenReturn(Optional.empty());
        when(vinculos.save(any(VinculoUsuarioBiblioteca.class)))
                .thenAnswer(chamada -> chamada.getArgument(0));

        VinculoUsuarioBiblioteca resultado =
                service.garantirVinculoAtual(usuario);

        assertEquals(PerfilUsuario.LEITOR, resultado.getPerfil());
    }

    @Test
    void deveRecusarUsuarioSemVinculoAtivo() {
        Usuario usuario = usuario(12L, PerfilUsuario.LEITOR);
        when(vinculos.findByUsuarioIdAndBibliotecaIdAndAtivoTrue(12L, 7L))
                .thenReturn(Optional.empty());

        assertThrows(
                ExcecaoAcessoBiblioteca.class,
                () -> service.exigirVinculoAtivo(usuario));
    }

    @Test
    void deveObterVinculoSuspensoSemReativaLo() {
        Usuario usuario = usuario(12L, PerfilUsuario.LEITOR);
        VinculoUsuarioBiblioteca suspenso = new VinculoUsuarioBiblioteca(
                usuario,
                biblioteca,
                PerfilUsuario.LEITOR);
        suspenso.desativar();
        when(vinculos.findByUsuarioIdAndBibliotecaId(12L, 7L))
                .thenReturn(Optional.of(suspenso));

        VinculoUsuarioBiblioteca resultado = service.obterVinculoAtual(usuario);

        assertSame(suspenso, resultado);
        assertEquals(false, resultado.getAtivo());
    }

    private Usuario usuario(Long id, PerfilUsuario perfil) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setPerfil(perfil);
        lenient().when(usuarios.findByIdForUpdate(id))
                .thenReturn(Optional.of(usuario));
        return usuario;
    }
}

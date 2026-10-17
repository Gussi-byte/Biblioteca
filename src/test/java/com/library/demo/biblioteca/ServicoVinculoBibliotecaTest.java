package com.library.demo.biblioteca;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.biblioteca.excecao.ExcecaoAcessoBiblioteca;
import com.library.demo.biblioteca.model.Biblioteca;
import com.library.demo.biblioteca.model.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.repository.VinculoUsuarioBibliotecaRepository;
import com.library.demo.biblioteca.servico.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.servico.ServicoVinculoBiblioteca;
import com.library.demo.usuario.model.PerfilUsuario;
import com.library.demo.usuario.model.Usuario;

@ExtendWith(MockitoExtension.class)
class ServicoVinculoBibliotecaTest {

    @Mock
    private VinculoUsuarioBibliotecaRepository vinculos;

    @Mock
    private ServicoBibliotecaAtual bibliotecaAtual;

    @Mock
    private Biblioteca biblioteca;

    private ServicoVinculoBiblioteca service;

    @BeforeEach
    void configurar() {
        service = new ServicoVinculoBiblioteca(vinculos, bibliotecaAtual);
        when(bibliotecaAtual.obter()).thenReturn(biblioteca);
        when(biblioteca.getId()).thenReturn(7L);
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
    void deveRecusarUsuarioSemVinculoAtivo() {
        Usuario usuario = usuario(12L, PerfilUsuario.LEITOR);
        when(vinculos.findByUsuarioIdAndBibliotecaIdAndAtivoTrue(12L, 7L))
                .thenReturn(Optional.empty());

        assertThrows(
                ExcecaoAcessoBiblioteca.class,
                () -> service.exigirVinculoAtivo(usuario));
    }

    private Usuario usuario(Long id, PerfilUsuario perfil) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setPerfil(perfil);
        return usuario;
    }
}

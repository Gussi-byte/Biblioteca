package com.library.demo.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.library.demo.biblioteca.dominio.ExcecaoAcessoBiblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.usuario.seguranca.ServicoDetalhesUsuario;

@ExtendWith(MockitoExtension.class)
class ServicoDetalhesUsuarioTest {

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private ServicoVinculoBiblioteca servicoVinculo;

    @Mock
    private VinculoUsuarioBiblioteca vinculo;

    private ServicoDetalhesUsuario service;

    @BeforeEach
    void configurar() {
        service = new ServicoDetalhesUsuario(usuarios, servicoVinculo);
    }

    @Test
    void deveUsarPerfilDaBibliotecaNaAutorizacao() {
        Usuario usuario = usuarioAtivo();
        when(usuarios.findByEmailIgnoreCase(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));
        when(servicoVinculo.obterVinculoAtual(usuario)).thenReturn(vinculo);
        when(vinculo.getPerfil()).thenReturn(PerfilUsuario.ADMINISTRADOR);
        when(vinculo.getAtivo()).thenReturn(true);

        var detalhes = service.loadUserByUsername(usuario.getEmail());

        assertEquals(
                "ROLE_ADMINISTRADOR",
                detalhes.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void devePermitirLoginComAutoridadeRestritaQuandoVinculoEstaSuspenso() {
        Usuario usuario = usuarioAtivo();
        when(usuarios.findByEmailIgnoreCase(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));
        when(servicoVinculo.obterVinculoAtual(usuario)).thenReturn(vinculo);
        when(vinculo.getAtivo()).thenReturn(false);

        var detalhes = service.loadUserByUsername(usuario.getEmail());

        assertEquals(
                "ROLE_SUSPENSO",
                detalhes.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void deveNegarLoginSemVinculoInstitucional() {
        Usuario usuario = usuarioAtivo();
        when(usuarios.findByEmailIgnoreCase(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));
        when(servicoVinculo.obterVinculoAtual(usuario))
                .thenThrow(new ExcecaoAcessoBiblioteca("Vínculo inativo."));

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername(usuario.getEmail()));
    }

    private Usuario usuarioAtivo() {
        Usuario usuario = new Usuario();
        usuario.setId(9L);
        usuario.setEmail("leitor@example.com");
        usuario.setSenha("senha-codificada");
        usuario.setPerfil(PerfilUsuario.LEITOR);
        usuario.setAtivo(true);
        return usuario;
    }
}

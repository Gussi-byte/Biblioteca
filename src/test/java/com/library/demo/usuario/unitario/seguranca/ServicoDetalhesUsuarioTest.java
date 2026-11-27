package com.library.demo.usuario.unitario.seguranca;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.usuario.seguranca.ServicoDetalhesUsuario;

/**
 * Confere o login central sem criar vínculos ou conceder cargos institucionais.
 */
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
        service = new ServicoDetalhesUsuario(usuarios);
    }

    @Test
    void loginNaoDeveConcederCargoInstitucional() {
        Usuario usuario = usuarioAtivo();
        when(usuarios.findByEmailIgnoreCase(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));

        var detalhes = service.loadUserByUsername(usuario.getEmail());

        assertEquals(
                "ROLE_PORTAL",
                detalhes.getAuthorities().iterator().next().getAuthority());
        verifyNoInteractions(servicoVinculo);
    }

    @Test
    void loginCentralNaoDeveConsultarSuspensaoInstitucional() {
        Usuario usuario = usuarioAtivo();
        when(usuarios.findByEmailIgnoreCase(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));

        var detalhes = service.loadUserByUsername(usuario.getEmail());

        assertEquals(
                "ROLE_PORTAL",
                detalhes.getAuthorities().iterator().next().getAuthority());
        verifyNoInteractions(servicoVinculo);
    }

    @Test
    void loginNaoDeveCriarVinculoInstitucional() {
        Usuario usuario = usuarioAtivo();
        when(usuarios.findByEmailIgnoreCase(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));

        var detalhes = service.loadUserByUsername(usuario.getEmail());

        assertEquals(
                "ROLE_PORTAL",
                detalhes.getAuthorities().iterator().next().getAuthority());
        verifyNoInteractions(servicoVinculo);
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

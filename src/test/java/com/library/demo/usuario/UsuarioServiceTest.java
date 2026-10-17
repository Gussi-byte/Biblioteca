package com.library.demo.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

import com.library.demo.biblioteca.model.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.servico.ServicoVinculoBiblioteca;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.usuario.dto.AtualizacaoPerfilDTO;
import com.library.demo.usuario.dto.CadastroUsuarioDTO;
import com.library.demo.usuario.model.PerfilUsuario;
import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.repository.UsuarioRepository;
import com.library.demo.usuario.service.UsuarioService;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private PasswordEncoder codificadorSenha;

    @Mock
    private ServicoVinculoBiblioteca servicoVinculo;

    @Mock
    private VinculoUsuarioBiblioteca vinculo;

    @InjectMocks
    private UsuarioService service;

    @BeforeEach
    void configurarVinculoInstitucional() {
        lenient().when(servicoVinculo.garantirVinculoAtual(any()))
                .thenReturn(vinculo);
        lenient().when(servicoVinculo.exigirVinculoAtivo(any()))
                .thenReturn(vinculo);
        lenient().when(vinculo.getPerfil())
                .thenReturn(PerfilUsuario.LEITOR);
    }

    @Test
    void deveAceitarTelefoneVazio() {
        CadastroUsuarioDTO dados = dadosValidos();
        dados.setTelefone("");

        when(codificadorSenha.encode("senha-segura"))
                .thenReturn("senha-codificada");
        when(usuarios.save(any(Usuario.class)))
                .thenAnswer(chamada -> chamada.getArgument(0));

        service.cadastrar(dados);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        assertNull(captor.getValue().getTelefone());
    }

    @Test
    void deveNormalizarTelefoneValido() {
        CadastroUsuarioDTO dados = dadosValidos();
        dados.setTelefone("(64) 91234-5678");

        when(codificadorSenha.encode("senha-segura"))
                .thenReturn("senha-codificada");
        when(usuarios.save(any(Usuario.class)))
                .thenAnswer(chamada -> chamada.getArgument(0));

        service.cadastrar(dados);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        assertEquals("64912345678", captor.getValue().getTelefone());
    }

    @Test
    void deveRecusarTelefoneIncompleto() {
        CadastroUsuarioDTO dados = dadosValidos();
        dados.setTelefone("(64) 1234");

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> service.cadastrar(dados));

        assertEquals("Informe um telefone válido com DDD.", erro.getMessage());
        verify(usuarios, never()).save(any());
    }

    @Test
    void deveRecusarEmailInvalido() {
        CadastroUsuarioDTO dados = dadosValidos();
        dados.setEmail("email-sem-dominio");

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> service.cadastrar(dados));

        assertEquals("Informe um e-mail válido.", erro.getMessage());
        verify(usuarios, never()).save(any());
    }

    @Test
    void deveRecusarEmailRepetido() {
        CadastroUsuarioDTO dados = dadosValidos();
        when(usuarios.existsByEmailIgnoreCase("leitor@example.com"))
                .thenReturn(true);

        ExcecaoConflitoNegocio erro = assertThrows(
                ExcecaoConflitoNegocio.class,
                () -> service.cadastrar(dados));

        assertEquals(
                "Já existe uma conta cadastrada com este e-mail.",
                erro.getMessage());
        verify(usuarios, never()).save(any());
    }

    @Test
    void deveRecusarNomeRepetidoIgnorandoEspacosExtras() {
        CadastroUsuarioDTO dados = dadosValidos();
        dados.setNomeUsuario("Maria   Silva");
        when(usuarios.existsByNomeUsuarioIgnoreCase("Maria Silva"))
                .thenReturn(true);

        ExcecaoConflitoNegocio erro = assertThrows(
                ExcecaoConflitoNegocio.class,
                () -> service.cadastrar(dados));

        assertEquals("Este nome de usuário já está em uso.", erro.getMessage());
        verify(usuarios, never()).save(any());
    }

    @Test
    void deveRecusarSenhaComMenosDeOitoCaracteres() {
        CadastroUsuarioDTO dados = dadosValidos();
        dados.setSenha("1234567");

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> service.cadastrar(dados));

        assertEquals(
                "A senha deve possuir pelo menos 8 caracteres.",
                erro.getMessage());
        verify(usuarios, never()).save(any());
    }

    @Test
    void deveAtualizarENormalizarOsDadosDoPerfil() {
        Usuario usuario = usuarioExistente();
        usuario.setGoogleSubject("google-123");
        AtualizacaoPerfilDTO dados = atualizacaoValida();

        when(usuarios.findById(15L)).thenReturn(Optional.of(usuario));
        when(usuarios.saveAndFlush(usuario)).thenReturn(usuario);

        var resposta = service.atualizarPerfil(15L, dados);

        assertEquals("Maria da Silva", usuario.getNomeUsuario());
        assertEquals("novo@example.com", usuario.getEmail());
        assertEquals("64912345678", usuario.getTelefone());
        assertTrue(resposta.getGoogleVinculado());
        verify(usuarios).existsByEmailIgnoreCaseAndIdNot(
                "novo@example.com", 15L);
        verify(usuarios).existsByNomeUsuarioIgnoreCaseAndIdNot(
                "Maria da Silva", 15L);
        verify(usuarios).saveAndFlush(usuario);
    }

    @Test
    void deveExporPerfilInstitucionalEmVezDoPerfilGlobal() {
        Usuario usuario = usuarioExistente();
        usuario.setPerfil(PerfilUsuario.LEITOR);
        when(vinculo.getPerfil()).thenReturn(
                PerfilUsuario.BIBLIOTECARIO);

        var resposta = service.buscarPerfil(usuario);

        assertEquals("BIBLIOTECARIO", resposta.getPerfil());
    }

    @Test
    void deveRecusarEmailDeOutroUsuarioAoAtualizarPerfil() {
        AtualizacaoPerfilDTO dados = atualizacaoValida();
        when(usuarios.findById(15L))
                .thenReturn(Optional.of(usuarioExistente()));
        when(usuarios.existsByEmailIgnoreCaseAndIdNot(
                "novo@example.com", 15L)).thenReturn(true);

        ExcecaoConflitoNegocio erro = assertThrows(
                ExcecaoConflitoNegocio.class,
                () -> service.atualizarPerfil(15L, dados));

        assertEquals(
                "Já existe uma conta cadastrada com este e-mail.",
                erro.getMessage());
        verify(usuarios, never()).save(any());
    }

    @Test
    void deveRecusarTelefoneInvalidoAoAtualizarPerfil() {
        AtualizacaoPerfilDTO dados = atualizacaoValida();
        dados.setTelefone("1234");

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> service.atualizarPerfil(15L, dados));

        assertEquals("Informe um telefone válido com DDD.", erro.getMessage());
        verify(usuarios, never()).findById(any());
    }

    private CadastroUsuarioDTO dadosValidos() {
        CadastroUsuarioDTO dados = new CadastroUsuarioDTO();
        dados.setNomeUsuario("Leitor Exemplo");
        dados.setEmail("leitor@example.com");
        dados.setTelefone(null);
        dados.setSenha("senha-segura");
        return dados;
    }

    private AtualizacaoPerfilDTO atualizacaoValida() {
        AtualizacaoPerfilDTO dados = new AtualizacaoPerfilDTO();
        dados.setNomeUsuario("  Maria   da Silva  ");
        dados.setEmail(" NOVO@EXAMPLE.COM ");
        dados.setTelefone("(64) 91234-5678");
        return dados;
    }

    private Usuario usuarioExistente() {
        Usuario usuario = new Usuario();
        usuario.setId(15L);
        usuario.setNomeUsuario("Maria Antiga");
        usuario.setEmail("antigo@example.com");
        usuario.setTelefone(null);
        usuario.setPerfil(PerfilUsuario.LEITOR);
        usuario.setAtivo(true);
        return usuario;
    }
}

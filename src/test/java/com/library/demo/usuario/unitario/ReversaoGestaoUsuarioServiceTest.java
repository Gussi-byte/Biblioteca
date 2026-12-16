package com.library.demo.usuario.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.emprestimo.persistencia.SolicitacaoRenovacaoRepository;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.usuario.aplicacao.ConsultaHistoricoUsuariosService;
import com.library.demo.usuario.aplicacao.GestaoUsuarioService;
import com.library.demo.usuario.dominio.HistoricoGestaoUsuario;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.TipoAlteracaoGestaoUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.HistoricoGestaoUsuarioRepository;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.reserva.persistencia.ReservaRepository;

/** Exercita o comando real: indicar uma reversão no histórico não substitui revalidar suas regras. */
@ExtendWith(MockitoExtension.class)
class ReversaoGestaoUsuarioServiceTest {
    @Mock private VinculoUsuarioBibliotecaRepository vinculos;
    @Mock private HistoricoGestaoUsuarioRepository historico;
    @Mock private ServicoBibliotecaAtual bibliotecaAtual;
    private final Biblioteca biblioteca = new Biblioteca("Unidade", "reversao-teste");
    private final Usuario operador = usuario(10L);
    private final Usuario alvo = usuario(21L);
    private GestaoUsuarioService servico;

    @BeforeEach
    void prepararServico() {
        servico = new GestaoUsuarioService(vinculos, mock(EmprestimoRepository.class),
                mock(ReservaRepository.class), historico, bibliotecaAtual, mock(ServicoNotificacao.class),
                mock(UsuarioRepository.class), mock(SolicitacaoRenovacaoRepository.class),
                mock(ConsultaHistoricoUsuariosService.class),
                mock(com.library.demo.emprestimo.aplicacao.EmprestimoService.class),
                mock(com.library.demo.reserva.aplicacao.ReservaService.class));
    }

    @Test
    void propriaContaNaoPodeSerAlteradaNemConsultarRegistro() {
        assertThrows(ExcecaoConflitoNegocio.class, () -> servico.reverterAlteracao(10L, 10L, 90L));
        verifyNoInteractions(vinculos, historico, bibliotecaAtual);
    }

    @Test
    void bibliotecarioNaoPodeExecutarReversao() {
        prepararOperador(PerfilUsuario.BIBLIOTECARIO);
        assertThrows(ExcecaoConflitoNegocio.class, () -> servico.reverterAlteracao(10L, 21L, 90L));
        verifyNoInteractions(historico);
        verificarSemEscrita();
    }

    @Test
    void administradorAlvoContinuaProtegido() {
        prepararOperador(PerfilUsuario.ADMINISTRADOR);
        prepararAlvo(PerfilUsuario.ADMINISTRADOR);
        assertThrows(ExcecaoConflitoNegocio.class, () -> servico.reverterAlteracao(10L, 21L, 90L));
        verifyNoInteractions(historico);
        verificarSemEscrita();
    }

    @Test
    void registroDeOutraUnidadeNaoPodeSerRevertido() {
        prepararOperador(PerfilUsuario.ADMINISTRADOR);
        prepararAlvo(PerfilUsuario.LEITOR);
        when(historico.findByIdAndUsuarioIdAndBibliotecaId(90L, 21L, 7L)).thenReturn(Optional.empty());
        assertThrows(ExcecaoRecursoNaoEncontrado.class, () -> servico.reverterAlteracao(10L, 21L, 90L));
        verificarSemEscrita();
    }

    enum Recusa { ANTIGA, REVERTIDA, ESTADO_DIVERGENTE }

    @ParameterizedTest
    @EnumSource(Recusa.class)
    void recusaDevePreservarVinculoERegistro(Recusa motivo) {
        prepararOperador(PerfilUsuario.ADMINISTRADOR);
        var vinculo = prepararAlvo(PerfilUsuario.LEITOR);
        var registro = registro(90L, TipoAlteracaoGestaoUsuario.STATUS, "false",
                motivo == Recusa.ESTADO_DIVERGENTE ? "false" : "true");
        if (motivo == Recusa.REVERTIDA) registro.marcarRevertidoPor(operador);
        var ultimo = motivo == Recusa.ANTIGA
                ? registro(91L, TipoAlteracaoGestaoUsuario.STATUS, "false", "true") : registro;
        when(historico.findByIdAndUsuarioIdAndBibliotecaId(90L, 21L, 7L)).thenReturn(Optional.of(registro));
        when(historico.findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDescIdDesc(21L, 7L))
                .thenReturn(List.of(ultimo));

        assertThrows(ExcecaoConflitoNegocio.class, () -> servico.reverterAlteracao(10L, 21L, 90L));

        assertTrue(vinculo.getAtivo());
        assertEquals(PerfilUsuario.LEITOR, vinculo.getPerfil());
        if (motivo != Recusa.REVERTIDA) assertNull(registro.getRevertidoEm());
        verificarSemEscrita();
    }

    @Test
    void reversaoDePerfilDevePreservarContratoERegistrarOperador() {
        prepararOperador(PerfilUsuario.ADMINISTRADOR);
        var vinculo = prepararAlvo(PerfilUsuario.BIBLIOTECARIO);
        var registro = registro(90L, TipoAlteracaoGestaoUsuario.PERFIL, "LEITOR", "BIBLIOTECARIO");
        when(historico.findByIdAndUsuarioIdAndBibliotecaId(90L, 21L, 7L)).thenReturn(Optional.of(registro));
        when(historico.findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDescIdDesc(21L, 7L))
                .thenReturn(List.of(registro));
        when(vinculos.saveAndFlush(vinculo)).thenReturn(vinculo);

        var resposta = servico.reverterAlteracao(10L, 21L, 90L);

        assertEquals(PerfilUsuario.LEITOR, vinculo.getPerfil());
        assertEquals("LEITOR", resposta.getPerfil());
        assertNotNull(registro.getRevertidoEm());
        assertEquals(operador, registro.getRevertidoPor());
        verify(historico).saveAndFlush(registro);
    }

    @Test
    void reversaoNaoPodeAtribuirCargoGestor() {
        prepararOperador(PerfilUsuario.GESTOR);
        var vinculo = prepararAlvo(PerfilUsuario.LEITOR);
        var registro = registro(90L, TipoAlteracaoGestaoUsuario.PERFIL, "GESTOR", "LEITOR");
        when(historico.findByIdAndUsuarioIdAndBibliotecaId(90L, 21L, 7L)).thenReturn(Optional.of(registro));
        when(historico.findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDescIdDesc(21L, 7L))
                .thenReturn(List.of(registro));

        assertThrows(ExcecaoConflitoNegocio.class, () -> servico.reverterAlteracao(10L, 21L, 90L));
        assertEquals(PerfilUsuario.LEITOR, vinculo.getPerfil());
        verificarSemEscrita();
    }

    private void verificarSemEscrita() {
        verify(vinculos, never()).saveAndFlush(any(VinculoUsuarioBiblioteca.class));
        verify(historico, never()).saveAndFlush(any(HistoricoGestaoUsuario.class));
    }

    private void prepararOperador(PerfilUsuario perfil) {
        ReflectionTestUtils.setField(biblioteca, "id", 7L);
        when(bibliotecaAtual.obter()).thenReturn(biblioteca);
        when(vinculos.findByUsuarioIdAndBibliotecaIdAndAtivoTrue(10L, 7L))
                .thenReturn(Optional.of(new VinculoUsuarioBiblioteca(operador, biblioteca, perfil)));
    }

    private VinculoUsuarioBiblioteca prepararAlvo(PerfilUsuario perfil) {
        var vinculo = new VinculoUsuarioBiblioteca(alvo, biblioteca, perfil);
        when(vinculos.findByUsuarioIdAndBibliotecaId(21L, 7L)).thenReturn(Optional.of(vinculo));
        return vinculo;
    }

    private HistoricoGestaoUsuario registro(Long id, TipoAlteracaoGestaoUsuario tipo, String antes, String depois) {
        var registro = new HistoricoGestaoUsuario(biblioteca, alvo, operador, tipo, antes, depois);
        ReflectionTestUtils.setField(registro, "id", id);
        return registro;
    }

    private static Usuario usuario(Long id) {
        var usuario = new Usuario();
        usuario.setId(id);
        usuario.setNomeUsuario("Pessoa " + id);
        usuario.setAtivo(true);
        return usuario;
    }
}

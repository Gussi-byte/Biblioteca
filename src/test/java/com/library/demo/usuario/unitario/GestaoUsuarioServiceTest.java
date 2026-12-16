package com.library.demo.usuario.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.emprestimo.persistencia.SolicitacaoRenovacaoRepository;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.usuario.aplicacao.GestaoUsuarioService;
import com.library.demo.usuario.aplicacao.ConsultaGestaoUsuariosService;
import com.library.demo.usuario.aplicacao.FotoPerfilService;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.HistoricoGestaoUsuario;
import com.library.demo.usuario.dominio.TipoAlteracaoGestaoUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.HistoricoGestaoUsuarioRepository;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/**
 * Confere permissões, suspensão e remoção de vínculos preservando a conta
 * global.
 */
@ExtendWith(MockitoExtension.class)
class GestaoUsuarioServiceTest {

        private static final Long BIBLIOTECA_ID = 7L;

        @Mock
        private VinculoUsuarioBibliotecaRepository vinculos;

        @Mock
        private ServicoBibliotecaAtual bibliotecaAtual;

        @Mock
        private EmprestimoRepository emprestimos;

        @Mock
        private ReservaRepository reservas;

        @Mock
        private HistoricoGestaoUsuarioRepository historicoGestao;

        @Mock
        private ServicoNotificacao notificacoes;

        @Mock
        private UsuarioRepository usuarios;

        @Mock
        private FotoPerfilService fotos;

        @Mock
        private SolicitacaoRenovacaoRepository renovacoes;

        @Mock
        private HistoricoGestaoUsuario alteracao;

        @Mock
        private Biblioteca biblioteca;

        private GestaoUsuarioService service;
        @Mock
        private VinculoUsuarioBibliotecaRepository.ResumoGestao resumo;

        @BeforeEach
        void preparar() {
                service = new GestaoUsuarioService(
                                vinculos,
                                emprestimos,
                                reservas,
                                historicoGestao,
                                bibliotecaAtual,
                                notificacoes,
                                usuarios,
                                renovacoes,
                                new com.library.demo.usuario.aplicacao.ConsultaHistoricoUsuariosService(
                                                vinculos, emprestimos, reservas, historicoGestao, bibliotecaAtual),
                                org.mockito.Mockito.mock(com.library.demo.emprestimo.aplicacao.EmprestimoService.class),
                                org.mockito.Mockito.mock(com.library.demo.reserva.aplicacao.ReservaService.class));
                lenient().when(bibliotecaAtual.obter()).thenReturn(biblioteca);
                lenient().when(biblioteca.getId()).thenReturn(BIBLIOTECA_ID);
                lenient().when(usuarios.findByIdForUpdate(any())).thenReturn(Optional.of(usuario(21L, "Leitor", true)));
                Usuario administrador = usuario(10L, "Administrador", true);
                lenient().when(vinculos.findByUsuarioIdAndBibliotecaIdAndAtivoTrue(
                                10L,
                                BIBLIOTECA_ID)).thenReturn(Optional.of(
                                                vinculo(administrador, PerfilUsuario.ADMINISTRADOR)));
        }

        @Test
        void deveListarUsuariosDaBibliotecaEProtegerAContaAtual() {
                Usuario administrador = usuario(10L, "Administrador", true);
                Usuario leitor = usuario(11L, "Leitor", true);
                var vinculoAdministrador = vinculo(administrador, PerfilUsuario.ADMINISTRADOR);
                var vinculoLeitor = vinculo(leitor, PerfilUsuario.LEITOR);
                prepararListagem(List.of(vinculoAdministrador, vinculoLeitor));

                var resposta = new ConsultaGestaoUsuariosService(vinculos, bibliotecaAtual)
                                .listar(10L, 0, 10, "", "", "").itens();

                assertEquals(2, resposta.size());
                assertFalse(resposta.get(0).isPodeAlterarPerfil());
                assertFalse(resposta.get(0).isPodeAlterarStatus());
                assertTrue(resposta.get(1).isPodeAlterarPerfil());
                assertTrue(resposta.get(1).isPodeAlterarStatus());
                assertEquals("LEITOR", resposta.get(1).getPerfil());
        }

        @Test
        void deveAlterarPerfilInstitucionalDeOutroUsuario() {
                Usuario leitor = usuario(11L, "Leitor", true);
                var vinculo = vinculo(leitor, PerfilUsuario.LEITOR);
                when(vinculos.findByUsuarioIdAndBibliotecaId(11L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculo));
                when(vinculos.saveAndFlush(vinculo)).thenReturn(vinculo);

                var resposta = service.alterarPerfil(
                                10L,
                                11L,
                                PerfilUsuario.BIBLIOTECARIO);

                assertEquals(PerfilUsuario.BIBLIOTECARIO, vinculo.getPerfil());
                assertEquals("BIBLIOTECARIO", resposta.getPerfil());
                verify(vinculos).saveAndFlush(vinculo);
        }

        @Test
        void deveSuspenderEReativarVinculoSemDesativarContaGlobal() {
                Usuario leitor = usuario(11L, "Leitor", true);
                var vinculo = vinculo(leitor, PerfilUsuario.LEITOR);
                when(vinculos.findByUsuarioIdAndBibliotecaId(11L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculo));
                when(vinculos.saveAndFlush(vinculo)).thenReturn(vinculo);

                var suspenso = service.alterarStatus(10L, 11L, false);
                assertFalse(vinculo.getAtivo());
                assertFalse(suspenso.isAtivo());
                assertTrue(suspenso.isContaAtiva());

                var reativado = service.alterarStatus(10L, 11L, true);
                assertTrue(vinculo.getAtivo());
                assertTrue(reativado.isAtivo());
        }

        @Test
        void deveImpedirAlteracaoDoProprioAcesso() {
                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class,
                                () -> service.alterarStatus(10L, 10L, false));

                assertEquals(
                                "Não é permitido alterar o próprio perfil ou acesso por esta tela.",
                                erro.getMessage());
                verify(vinculos, never()).findByUsuarioIdAndBibliotecaId(10L, BIBLIOTECA_ID);
        }

        @Test
        void deveProtegerAdministradorDeAlteracoesPorOutroAdministrador() {
                Usuario administrador = usuario(12L, "Outro administrador", true);
                var vinculo = vinculo(administrador, PerfilUsuario.ADMINISTRADOR);
                when(vinculos.findByUsuarioIdAndBibliotecaId(12L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculo));
                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class,
                                () -> service.alterarPerfil(10L, 12L, PerfilUsuario.LEITOR));

                assertEquals(
                                "O gestor está protegido e somente ele pode gerenciar administradores.",
                                erro.getMessage());
                verify(vinculos, never()).saveAndFlush(vinculo);
        }

        @Test
        void bibliotecarioDeveBloquearLeitorMasNaoAlterarPerfil() {
                Usuario bibliotecario = usuario(20L, "Bibliotecario", true);
                Usuario leitor = usuario(21L, "Leitor", true);
                var vinculoBibliotecario = vinculo(
                                bibliotecario,
                                PerfilUsuario.BIBLIOTECARIO);
                var vinculoLeitor = vinculo(leitor, PerfilUsuario.LEITOR);
                when(vinculos.findByUsuarioIdAndBibliotecaIdAndAtivoTrue(
                                20L,
                                BIBLIOTECA_ID)).thenReturn(Optional.of(vinculoBibliotecario));
                when(vinculos.findByUsuarioIdAndBibliotecaId(21L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculoLeitor));
                prepararListagem(List.of(vinculoLeitor));
                when(vinculos.saveAndFlush(vinculoLeitor)).thenReturn(vinculoLeitor);

                var listagem = new ConsultaGestaoUsuariosService(vinculos, bibliotecaAtual)
                                .listar(20L, 0, 10, "", "", "").itens();
                var resposta = service.alterarStatus(20L, 21L, false);

                assertFalse(listagem.get(0).isPodeAlterarPerfil());
                assertTrue(listagem.get(0).isPodeAlterarStatus());
                assertFalse(resposta.isAtivo());
                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class,
                                () -> service.alterarPerfil(
                                                20L,
                                                21L,
                                                PerfilUsuario.BIBLIOTECARIO));
                assertEquals("Somente administradores e o gestor podem realizar esta ação.", erro.getMessage());
        }

        @Test
        void bibliotecarioDeveEnviarMensagemAoUsuarioDaBibliotecaAtual() {
                Usuario bibliotecario = usuario(20L, "Bibliotecario", true);
                Usuario leitor = usuario(21L, "Leitor", true);
                when(vinculos.findByUsuarioIdAndBibliotecaIdAndAtivoTrue(
                                20L,
                                BIBLIOTECA_ID)).thenReturn(Optional.of(
                                                vinculo(bibliotecario, PerfilUsuario.BIBLIOTECARIO)));
                when(vinculos.findByUsuarioIdAndBibliotecaId(21L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculo(leitor, PerfilUsuario.LEITOR)));

                service.enviarMensagem(20L, 21L, "A obra reservada já está disponível.");

                verify(notificacoes).notificarAvisoAdministrativo(
                                leitor,
                                bibliotecario,
                                "A obra reservada já está disponível.");
        }

        @Test
        void deveRecusarMensagemParaContaGlobalmenteInativa() {
                Usuario leitor = usuario(21L, "Leitor inativo", false);
                when(vinculos.findByUsuarioIdAndBibliotecaId(21L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculo(leitor, PerfilUsuario.LEITOR)));

                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class,
                                () -> service.enviarMensagem(10L, 21L, "Mensagem"));

                assertEquals(
                                "A conta está desativada e não pode receber mensagens no sistema.",
                                erro.getMessage());
                verify(notificacoes, never()).notificarAvisoAdministrativo(
                                any(),
                                any(),
                                any());
        }

        @Test
        void administradorDeveRemoverVinculoSemExcluirContaGlobal() {
                Usuario leitor = usuario(21L, "Conta descartavel", true);
                var vinculoLeitor = vinculo(leitor, PerfilUsuario.LEITOR);
                when(vinculos.findByUsuarioIdAndBibliotecaId(21L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculoLeitor));

                service.excluirConta(10L, 21L);

                verify(renovacoes).deleteByEmprestimoUsuarioIdAndEmprestimoBibliotecaId(21L, BIBLIOTECA_ID);
                verify(emprestimos).deleteByUsuarioIdAndBibliotecaId(21L, BIBLIOTECA_ID);
                verify(reservas).deleteByUsuarioIdAndBibliotecaId(21L, BIBLIOTECA_ID);
                verify(historicoGestao).deleteByUsuarioIdAndBibliotecaId(21L, BIBLIOTECA_ID);
                verify(vinculos).delete(vinculoLeitor);
                verify(vinculos).flush();
                verify(usuarios, never()).delete(any());
                verify(fotos, never()).remover(any());
                verify(notificacoes, never()).excluirTodasDoUsuario(any());
        }

        @Test
        void deveInformarAntesDaRemocaoQuandoHaReservaEmAndamento() {
                Usuario leitor = usuario(21L, "Conta com historico", true);
                var vinculoLeitor = vinculo(leitor, PerfilUsuario.LEITOR);
                when(vinculos.findByUsuarioIdAndBibliotecaId(21L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculoLeitor));
                when(reservas.existsByUsuarioIdAndBibliotecaIdAndStatusIn(21L, BIBLIOTECA_ID,
                                List.of(StatusReserva.PENDENTE, StatusReserva.APROVADA))).thenReturn(true);

                var resposta = service.consultarExclusao(10L, 21L);

                assertFalse(resposta.permitida());
                assertTrue(resposta.motivo().contains("reservas em andamento"));
                verify(fotos, never()).remover(21L);
        }

        @Test
        void deveBloquearRemocaoComEmprestimoAtivo() {
                Usuario leitor = usuario(21L, "Conta com historico", true);
                var vinculoLeitor = vinculo(leitor, PerfilUsuario.LEITOR);
                when(vinculos.findByUsuarioIdAndBibliotecaId(21L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculoLeitor));
                when(emprestimos.existsByUsuarioIdAndBibliotecaIdAndStatus(21L, BIBLIOTECA_ID,
                                StatusEmprestimo.ATIVO)).thenReturn(true);

                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class,
                                () -> service.excluirConta(10L, 21L));

                assertEquals(
                                "Resolva os empréstimos ativos e as reservas em andamento antes de remover o vínculo.",
                                erro.getMessage());
                verify(fotos, never()).remover(21L);
                verify(usuarios, never()).delete(any());
        }

        @Test
        void historicoDeveSerConsultadoSomenteNaBibliotecaAtual() {
                Usuario leitor = usuario(11L, "Leitor", true);
                var vinculoLeitor = vinculo(leitor, PerfilUsuario.LEITOR);
                when(vinculos.findByUsuarioIdAndBibliotecaId(11L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculoLeitor));
                when(emprestimos
                                .findTop20DistinctByUsuarioIdAndBibliotecaIdOrderByDataEmprestimoDescIdDesc(
                                                11L,
                                                BIBLIOTECA_ID))
                                .thenReturn(List.of());
                when(reservas.findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDesc(
                                11L,
                                BIBLIOTECA_ID)).thenReturn(List.of());
                when(emprestimos.countByUsuarioIdAndBibliotecaId(11L, BIBLIOTECA_ID))
                                .thenReturn(3L);
                when(reservas.countByUsuarioIdAndBibliotecaId(11L, BIBLIOTECA_ID))
                                .thenReturn(2L);

                var resposta = service.consultarHistorico(10L, 11L);

                assertEquals(3L, resposta.totalEmprestimos());
                assertEquals(2L, resposta.totalReservas());
                assertTrue(resposta.itens().isEmpty());
        }

        @Test
        void administradorDeveReverterUltimaSuspensaoCompativel() {
                Usuario leitor = usuario(11L, "Leitor", true);
                var vinculoLeitor = vinculo(leitor, PerfilUsuario.LEITOR);
                vinculoLeitor.desativar();
                when(vinculos.findByUsuarioIdAndBibliotecaId(11L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculoLeitor));
                when(historicoGestao.findByIdAndUsuarioIdAndBibliotecaId(
                                90L,
                                11L,
                                BIBLIOTECA_ID)).thenReturn(Optional.of(alteracao));
                when(historicoGestao
                                .findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDescIdDesc(
                                                11L,
                                                BIBLIOTECA_ID))
                                .thenReturn(List.of(alteracao));
                when(alteracao.getId()).thenReturn(90L);
                when(alteracao.getTipo()).thenReturn(TipoAlteracaoGestaoUsuario.STATUS);
                when(alteracao.getValorAnterior()).thenReturn("true");
                when(alteracao.getValorNovo()).thenReturn("false");
                when(vinculos.saveAndFlush(vinculoLeitor)).thenReturn(vinculoLeitor);

                var resposta = service.reverterAlteracao(10L, 11L, 90L);

                assertTrue(resposta.isAtivo());
                verify(alteracao).marcarRevertidoPor(any(Usuario.class));
                verify(historicoGestao).saveAndFlush(alteracao);
        }

        @Test
        void deveRecusarReativacaoSeAContaGlobalEstiverInativa() {
                Usuario usuario = usuario(11L, "Conta inativa", false);
                var vinculo = vinculo(usuario, PerfilUsuario.LEITOR);
                vinculo.desativar();
                when(vinculos.findByUsuarioIdAndBibliotecaId(11L, BIBLIOTECA_ID))
                                .thenReturn(Optional.of(vinculo));

                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class,
                                () -> service.alterarStatus(10L, 11L, true));

                assertEquals(
                                "A conta global está inativa e não pode receber acesso.",
                                erro.getMessage());
                verify(vinculos, never()).saveAndFlush(vinculo);
        }

        private void prepararListagem(List<VinculoUsuarioBiblioteca> itens) {
                when(vinculos.consultarGestao(eq(BIBLIOTECA_ID), eq("%%"), isNull(), isNull(), any()))
                                .thenReturn(new PageImpl<>(itens, PageRequest.of(0, 10), itens.size()));
                when(vinculos.resumirGestao(eq(BIBLIOTECA_ID), any())).thenReturn(resumo);
        }

        private VinculoUsuarioBiblioteca vinculo(
                        Usuario usuario,
                        PerfilUsuario perfil) {
                return new VinculoUsuarioBiblioteca(
                                usuario,
                                new Biblioteca("Biblioteca de Teste", "biblioteca-teste"),
                                perfil);
        }

        private Usuario usuario(Long id, String nome, boolean ativo) {
                Usuario usuario = new Usuario();
                usuario.setId(id);
                usuario.setNomeUsuario(nome);
                usuario.setEmail(nome.toLowerCase().replace(" ", ".") + "@example.com");
                usuario.setPerfil(PerfilUsuario.LEITOR);
                usuario.setAtivo(ativo);
                return usuario;
        }
}

package com.library.demo.emprestimo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.catalogo.dominio.Autor;
import com.library.demo.catalogo.dominio.Categoria;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.persistencia.ObraRepository;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.aplicacao.CirculacaoAcervoService;
import com.library.demo.acervo.aplicacao.CirculacaoAcervoService.ContextoCirculacao;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.emprestimo.aplicacao.dto.EmprestimoCriacaoRequest;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.SolicitacaoRenovacao;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.emprestimo.dominio.StatusSolicitacaoRenovacao;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.emprestimo.persistencia.SolicitacaoRenovacaoRepository;
import com.library.demo.emprestimo.aplicacao.EmprestimoService;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Confere criação e devolução de empréstimos, disponibilidade e isolamento institucional. */
@ExtendWith(MockitoExtension.class)
class EmprestimoServiceTest {

        @Mock
        EmprestimoRepository emprestimos;
        @Mock
        ObraRepository obras;
        @Mock
        UsuarioRepository usuarios;
        @Mock
        ServicoNotificacao notificacoes;
        @Mock
        SolicitacaoRenovacaoRepository renovacoes;
        @Mock
        ServicoBibliotecaAtual bibliotecaAtual;
        @Mock
        Biblioteca biblioteca;
        @Mock
        SincronizadorAcervoLegado estruturaAcervo;
        @Mock
        CirculacaoAcervoService circulacaoAcervo;
        @Mock
        ServicoVinculoBiblioteca vinculos;
        @Mock
        Exemplar exemplar;
        @Mock
        RegistroAcervo registro;

        @Spy
        private Clock clock = Clock.fixed(
                        Instant.parse("2026-09-22T15:00:00Z"), ZoneOffset.UTC);

        @InjectMocks
        private EmprestimoService service;

        @BeforeEach
        void configurarBibliotecaAtual() {
                lenient().when(bibliotecaAtual.obter()).thenReturn(biblioteca);
                lenient().when(biblioteca.getId()).thenReturn(1L);
                lenient().when(exemplar.getId()).thenReturn(11L);
                lenient().when(exemplar.getBiblioteca()).thenReturn(biblioteca);
                lenient().when(exemplar.getRegistroAcervo()).thenReturn(registro);
                lenient().when(registro.getId()).thenReturn(12L);
                lenient().when(registro.getBiblioteca()).thenReturn(biblioteca);
                Obra obraLegada = obra(1L);
                lenient().when(registro.getObraLegada()).thenReturn(obraLegada);
                lenient().when(circulacaoAcervo.bloquearPorObra(any()))
                                .thenReturn(new ContextoCirculacao(registro, exemplar));
                lenient().when(circulacaoAcervo.bloquearExemplar(any(), any()))
                                .thenReturn(exemplar);
        }

        @Test
        void deveBloquearObraAoCriarEmprestimo() {
                Obra obra = obra(1L);
                Usuario usuario = usuario(2L);
                EmprestimoCriacaoRequest dto = new EmprestimoCriacaoRequest();
                dto.setObraId(obra.getId());
                dto.setUsuarioId(usuario.getId());
                dto.setDataEmprestimo(LocalDate.of(2026, 9, 22));
                dto.setDataDevolucaoPrevista(LocalDate.of(2026, 10, 6));

                when(obras.findByIdAndBibliotecaIdForUpdate(obra.getId(), 1L))
                                .thenReturn(Optional.of(obra));
                when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
                when(emprestimos.save(any(Emprestimo.class))).thenAnswer(chamada -> chamada.getArgument(0));

                service.criar(dto);

                var ordem = inOrder(vinculos, obras, circulacaoAcervo);
                ordem.verify(vinculos).bloquearVinculoAtivo(usuario);
                ordem.verify(obras).findByIdAndBibliotecaIdForUpdate(obra.getId(), 1L);
                ordem.verify(circulacaoAcervo).bloquearPorObra(obra);
                assertEquals(StatusObra.EMPRESTADO, obra.getStatus());
                verify(exemplar).emprestar();
                verify(circulacaoAcervo).salvar(exemplar);
                verify(vinculos).bloquearVinculoAtivo(usuario);
                verify(estruturaAcervo).sincronizarStatusCom(obra);
                verify(notificacoes).notificarEmprestimoRealizado(any(Emprestimo.class));
        }

        @Test
        void deveExigirDadosObrigatoriosAoCriar() {
                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class, () -> service.criar(null));

                assertEquals("Obra, usuário e datas são obrigatórios.", erro.getMessage());
                verifyNoInteractions(obras, usuarios, emprestimos, notificacoes);
        }

        @Test
        void deveRecusarPrevisaoAnteriorAoEmprestimo() {
                EmprestimoCriacaoRequest dto = novoEmprestimo(1L, 2L,
                                LocalDate.of(2026, 9, 22), LocalDate.of(2026, 9, 21));

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class, () -> service.criar(dto));

                assertTrue(erro.getMessage().contains("não pode ser anterior"));
                verifyNoInteractions(obras, usuarios, emprestimos, notificacoes);
        }

        @Test
        void deveRecusarUsuarioInativo() {
                Usuario usuario = usuario(2L);
                usuario.setAtivo(false);
                EmprestimoCriacaoRequest dto = novoEmprestimo(1L, 2L,
                                LocalDate.of(2026, 9, 22), LocalDate.of(2026, 9, 30));
                when(usuarios.findById(2L)).thenReturn(Optional.of(usuario));

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class, () -> service.criar(dto));

                assertTrue(erro.getMessage().contains("inativo"));
                verifyNoInteractions(obras, vinculos, circulacaoAcervo);
                verify(emprestimos, never()).save(any());
        }

        @Test
        void deveRecusarObraComEmprestimoAtivoMesmoSeStatusEstiverDisponivel() {
                Obra obra = obra(1L);
                Usuario usuario = usuario(2L);
                EmprestimoCriacaoRequest dto = novoEmprestimo(1L, 2L,
                                LocalDate.of(2026, 9, 22), LocalDate.of(2026, 9, 30));
                when(obras.findByIdAndBibliotecaIdForUpdate(1L, 1L))
                                .thenReturn(Optional.of(obra));
                when(usuarios.findById(2L)).thenReturn(Optional.of(usuario));
                when(emprestimos.existsByExemplarIdAndStatus(11L, StatusEmprestimo.ATIVO)).thenReturn(true);

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class, () -> service.criar(dto));

                assertTrue(erro.getMessage().contains("não está disponível"));
                verify(emprestimos, never()).save(any());
        }

        @Test
        void deveEncerrarRenovacaoPendenteAoDevolver() {
                Emprestimo emprestimo = emprestimoAtivo(10L);
                SolicitacaoRenovacao pedido = new SolicitacaoRenovacao(
                                emprestimo, LocalDateTime.of(2026, 9, 22, 10, 0));

                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L)).thenReturn(Optional.of(emprestimo));
                when(renovacoes.findByEmprestimoIdAndStatus(10L, StatusSolicitacaoRenovacao.PENDENTE))
                                .thenReturn(List.of(pedido));
                when(emprestimos.save(emprestimo)).thenReturn(emprestimo);

                service.devolver(10L);

                assertEquals(StatusEmprestimo.DEVOLVIDO, emprestimo.getStatus());
                assertEquals(StatusObra.DISPONIVEL, emprestimo.getObra().getStatus());
                verify(exemplar).registrarDevolucao();
                verify(estruturaAcervo).sincronizarStatusCom(emprestimo.getObra());
                assertEquals(StatusSolicitacaoRenovacao.REJEITADA, pedido.getStatus());
                assertEquals("Empréstimo devolvido antes da análise da renovação.", pedido.getObservacao());
                verify(notificacoes).notificarRenovacaoRejeitada(emprestimo);
        }

        @Test
        void deveTratarSegundaDevolucaoComoOperacaoIdempotente() {
                Emprestimo emprestimo = emprestimoAtivo(10L);
                emprestimo.setStatus(StatusEmprestimo.DEVOLVIDO);
                emprestimo.setDataDevolucaoReal(LocalDate.of(2026, 9, 20));
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L)).thenReturn(Optional.of(emprestimo));

                Map<String, Object> resposta = service.devolver(10L);

                assertEquals("DEVOLVIDO", resposta.get("status"));
                verify(emprestimos, never()).save(any());
                verify(renovacoes).existsByEmprestimoId(10L);
                verifyNoInteractions(notificacoes);
        }

        @Test
        void deveOcultarEmprestimoDeOutraBibliotecaNaDevolucao() {
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L))
                                .thenReturn(Optional.empty());

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class,
                                () -> service.devolver(10L));

                assertEquals("Empréstimo não encontrado.", erro.getMessage());
                verify(emprestimos).bloquearPorIdEBiblioteca(10L, 1L);
        }

        @Test
        void deveImpedirExclusaoQuandoExisteHistoricoDeRenovacao() {
                Emprestimo emprestimo = emprestimoAtivo(10L);
                emprestimo.getObra().setStatus(StatusObra.EMPRESTADO);
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L)).thenReturn(Optional.of(emprestimo));
                when(renovacoes.existsByEmprestimoId(10L)).thenReturn(true);

                assertThrows(ExcecaoConflitoNegocio.class, () -> service.excluir(10L));

                verify(emprestimos, never()).delete(any());
                assertEquals(StatusObra.EMPRESTADO, emprestimo.getObra().getStatus());
        }

        @Test
        void deveLiberarObraAoExcluirEmprestimoAtivo() {
                Emprestimo emprestimo = emprestimoAtivo(10L);
                emprestimo.getObra().setStatus(StatusObra.EMPRESTADO);
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L)).thenReturn(Optional.of(emprestimo));

                service.excluir(10L);

                assertEquals(StatusObra.DISPONIVEL, emprestimo.getObra().getStatus());
                verify(obras).save(emprestimo.getObra());
                verify(estruturaAcervo).sincronizarStatusCom(emprestimo.getObra());
                verify(emprestimos).delete(emprestimo);
        }

        @Test
        void deveDescreverTodosOsLimitesDePrazoNaFilaAdministrativa() {
                List<Emprestimo> fila = List.of(
                                emprestimoComPrazo(1L, LocalDate.of(2026, 9, 24)),
                                emprestimoComPrazo(2L, LocalDate.of(2026, 9, 23)),
                                emprestimoComPrazo(3L, LocalDate.of(2026, 9, 22)),
                                emprestimoComPrazo(4L, LocalDate.of(2026, 9, 21)),
                                emprestimoComPrazo(5L, LocalDate.of(2026, 9, 20)));
                when(emprestimos.consultarFilaAdministrativa(
                                1L, StatusEmprestimo.ATIVO,
                                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 1)))
                                .thenReturn(fila);
                when(renovacoes.findEmprestimoIdsComHistoricoByBibliotecaId(1L))
                                .thenReturn(List.of(2L));

                List<Map<String, Object>> resposta = service.listar();

                assertEquals(List.of("2 dias restantes", "1 dia restante", "Vence hoje",
                                "1 dia em atraso", "2 dias em atraso"),
                                resposta.stream().map(item -> item.get("prazo")).toList());
                assertEquals("ATRASADO", resposta.get(4).get("status"));
                assertFalse((boolean) resposta.get(1).get("podeExcluir"));
                assertEquals(
                                "Este empréstimo possui histórico de renovação e deve ser preservado.",
                                resposta.get(1).get("restricaoExclusao"));
        }

        @Test
        @SuppressWarnings("unchecked")
        void deveOferecerSomenteObrasDisponiveisEUsuariosAtivos() {
                Obra disponivel = obra(1L);
                Obra indisponivel = obra(2L);
                indisponivel.setStatus(StatusObra.EMPRESTADO);
                Usuario ativo = usuario(3L);
                Usuario inativo = usuario(4L);
                inativo.setAtivo(false);
                when(obras.findAllByBibliotecaId(1L))
                                .thenReturn(List.of(disponivel, indisponivel));
                when(vinculos.listarUsuariosAtivosDaBibliotecaAtual()).thenReturn(List.of(ativo));

                Map<String, Object> opcoes = service.opcoes();

                List<Map<String, Object>> obrasDisponiveis = (List<Map<String, Object>>) opcoes.get("obras");
                List<Map<String, Object>> usuariosAtivos = (List<Map<String, Object>>) opcoes.get("usuarios");
                assertEquals(1, obrasDisponiveis.size());
                assertEquals("Autor não informado", obrasDisponiveis.get(0).get("autor"));
                assertEquals(List.of(3L), usuariosAtivos.stream().map(item -> item.get("id")).toList());
        }

        @Test
        void deveProjetarMetadadosDoEmprestimoNoPerfil() {
                Emprestimo emprestimo = emprestimoAtivo(10L);
                Autor autor = new Autor("Machado de Assis");
                Categoria categoria = new Categoria();
                categoria.setNome("Romance");
                emprestimo.getObra().setAutores(List.of(autor));
                emprestimo.getObra().setCategorias(List.of(categoria));
                when(emprestimos
                                .findDistinctByUsuarioIdAndBibliotecaIdOrderByDataEmprestimoDescIdDesc(2L, 1L))
                                .thenReturn(List.of(emprestimo));

                var resposta = service.listarDoUsuario(2L).get(0);

                assertEquals("Machado de Assis", resposta.autor());
                assertEquals("Romance", resposta.categoria());
                assertEquals(11L, resposta.exemplarId());
                assertEquals(8, resposta.diasRestantes());
        }

        @Test
        void deveRearmarAvisoQuandoPrazoMudar() {
                Emprestimo emprestimo = emprestimoAtivo(10L);
                emprestimo.registrarAvisoDevolucao(LocalDateTime.of(2026, 9, 22, 10, 0));

                emprestimo.setDataDevolucaoPrevista(LocalDate.of(2026, 10, 7));

                assertNull(emprestimo.getAvisoDevolucaoEnviadoEm());
        }

        private Emprestimo emprestimoAtivo(Long id) {
                Emprestimo emprestimo = new Emprestimo();
                org.springframework.test.util.ReflectionTestUtils.setField(emprestimo, "id", id);
                emprestimo.vincularAoAcervo(obra(1L), registro, exemplar);
                emprestimo.setUsuario(usuario(2L));
                emprestimo.setDataEmprestimo(LocalDate.of(2026, 9, 1));
                emprestimo.setDataDevolucaoPrevista(LocalDate.of(2026, 9, 30));
                return emprestimo;
        }

        private Emprestimo emprestimoComPrazo(Long id, LocalDate prazo) {
                Emprestimo emprestimo = emprestimoAtivo(id);
                emprestimo.setDataDevolucaoPrevista(prazo);
                return emprestimo;
        }

        private EmprestimoCriacaoRequest novoEmprestimo(Long obraId, Long usuarioId,
                        LocalDate retirada, LocalDate devolucao) {
                EmprestimoCriacaoRequest dto = new EmprestimoCriacaoRequest();
                dto.setObraId(obraId);
                dto.setUsuarioId(usuarioId);
                dto.setDataEmprestimo(retirada);
                dto.setDataDevolucaoPrevista(devolucao);
                return dto;
        }

        private Obra obra(Long id) {
                Obra obra = new Obra();
                obra.setId(id);
                obra.setTitulo("Dom Casmurro");
                obra.setStatus(StatusObra.DISPONIVEL);
                obra.associarBiblioteca(biblioteca);
                return obra;
        }

        private Usuario usuario(Long id) {
                Usuario usuario = new Usuario();
                usuario.setId(id);
                usuario.setNomeUsuario("Leitor");
                usuario.setEmail("leitor@example.com");
                usuario.setAtivo(true);
                return usuario;
        }
}

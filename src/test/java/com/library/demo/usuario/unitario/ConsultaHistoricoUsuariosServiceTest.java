package com.library.demo.usuario.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.usuario.aplicacao.ConsultaHistoricoUsuariosService;
import com.library.demo.usuario.dominio.HistoricoGestaoUsuario;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.TipoAlteracaoGestaoUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.HistoricoGestaoUsuarioRepository;

/** Preserva autorização, recorte e indicação de reversão na consulta isolada do histórico. */
@ExtendWith(MockitoExtension.class)
class ConsultaHistoricoUsuariosServiceTest {
    private static final Long UNIDADE = 7L;
    private static final Long OPERADOR = 10L;
    private static final Long LEITOR = 21L;
    @Mock private VinculoUsuarioBibliotecaRepository vinculos;
    @Mock private EmprestimoRepository emprestimos;
    @Mock private ReservaRepository reservas;
    @Mock private HistoricoGestaoUsuarioRepository historico;
    @Mock private ServicoBibliotecaAtual bibliotecaAtual;
    private final Biblioteca biblioteca = new Biblioteca("Unidade de teste", "historico-teste");
    private final Usuario pessoa = usuario(LEITOR, "Leitor");
    private final Usuario equipe = usuario(OPERADOR, "Equipe");

    private ConsultaHistoricoUsuariosService servico() {
        return new ConsultaHistoricoUsuariosService(vinculos, emprestimos, reservas, historico, bibliotecaAtual);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = { 0, -1 })
    void identificadorInvalidoNaoDeveConsultarDados(Long id) {
        assertThrows(IllegalArgumentException.class, () -> servico().consultarHistorico(OPERADOR, id));
        verifyNoInteractions(vinculos, bibliotecaAtual, emprestimos, reservas, historico);
    }

    @Test
    void leitorNaoPodeConsultarHistoricoAdministrativo() {
        prepararOperador(PerfilUsuario.LEITOR);
        assertThrows(ExcecaoConflitoNegocio.class, () -> servico().consultarHistorico(OPERADOR, LEITOR));
        verifyNoInteractions(emprestimos, reservas, historico);
        verify(vinculos, never()).findByUsuarioIdAndBibliotecaId(any(), any());
    }

    @Test
    void operadorSemVinculoAtivoNaoPodeConsultarHistorico() {
        prepararUnidade();
        when(vinculos.findByUsuarioIdAndBibliotecaIdAndAtivoTrue(OPERADOR, UNIDADE)).thenReturn(Optional.empty());
        assertThrows(ExcecaoConflitoNegocio.class, () -> servico().consultarHistorico(OPERADOR, LEITOR));
        verifyNoInteractions(emprestimos, reservas, historico);
    }

    @Test
    void alvoDeOutraBibliotecaNaoDeveVazarHistorico() {
        prepararOperador(PerfilUsuario.ADMINISTRADOR);
        when(vinculos.findByUsuarioIdAndBibliotecaId(LEITOR, UNIDADE)).thenReturn(Optional.empty());
        assertThrows(ExcecaoRecursoNaoEncontrado.class, () -> servico().consultarHistorico(OPERADOR, LEITOR));
        verifyNoInteractions(emprestimos, reservas, historico);
    }

    @Test
    void deveLimitarItensSemTruncarTotaisEPreservarOrdemDosTresFluxos() {
        prepararOperador(PerfilUsuario.ADMINISTRADOR);
        permitirAlvo(PerfilUsuario.LEITOR);
        List<Emprestimo> circulacao = new ArrayList<>();
        List<Reserva> pedidos = new ArrayList<>();
        List<HistoricoGestaoUsuario> alteracoes = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Emprestimo emprestimo = mock(Emprestimo.class);
            var obra = new com.library.demo.acervo.compatibilidade.Obra();
            obra.setTitulo("Obra " + i);
            when(emprestimo.getId()).thenReturn((long) i + 1);
            when(emprestimo.getObra()).thenReturn(obra);
            when(emprestimo.getStatus()).thenReturn(StatusEmprestimo.ATIVO);
            when(emprestimo.getDataEmprestimo()).thenReturn(LocalDate.of(2026, 10, 1).plusDays(i));
            circulacao.add(emprestimo);
            Reserva reserva = mock(Reserva.class);
            when(reserva.getId()).thenReturn((long) i + 101);
            when(reserva.getObra()).thenReturn(obra);
            when(reserva.getStatus()).thenReturn(com.library.demo.reserva.dominio.StatusReserva.PENDENTE);
            when(reserva.getCriadoEm()).thenReturn(LocalDateTime.of(2026, 11, 1, 12, 0).plusDays(i));
            pedidos.add(reserva);
            alteracoes.add(alteracao((long) i + 201, LocalDateTime.of(2026, 11, 28, 12, 0).minusHours(i), true));
        }
        when(emprestimos.findTop20DistinctByUsuarioIdAndBibliotecaIdOrderByDataEmprestimoDescIdDesc(LEITOR, UNIDADE))
                .thenReturn(circulacao);
        when(reservas.findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDesc(LEITOR, UNIDADE)).thenReturn(pedidos);
        when(historico.findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDescIdDesc(LEITOR, UNIDADE))
                .thenReturn(alteracoes);
        when(emprestimos.countByUsuarioIdAndBibliotecaId(LEITOR, UNIDADE)).thenReturn(80L);
        when(reservas.countByUsuarioIdAndBibliotecaId(LEITOR, UNIDADE)).thenReturn(70L);
        when(historico.countByUsuarioIdAndBibliotecaId(LEITOR, UNIDADE)).thenReturn(60L);

        var resposta = servico().consultarHistorico(OPERADOR, LEITOR);

        assertEquals(30, resposta.itens().size());
        assertEquals(80, resposta.totalEmprestimos());
        assertEquals(70, resposta.totalReservas());
        assertEquals(60, resposta.totalAlteracoes());
        assertEquals(20, resposta.itens().stream().filter(item -> item.tipo().equals("GESTAO_STATUS")).count());
        assertEquals(10, resposta.itens().stream().filter(item -> item.tipo().equals("RESERVA")).count());
        assertEquals(201L, resposta.itens().getFirst().id());
        for (int i = 1; i < resposta.itens().size(); i++) {
            assertFalse(resposta.itens().get(i).ocorridoEm().isAfter(resposta.itens().get(i - 1).ocorridoEm()));
        }
    }

    @ParameterizedTest
    @CsvSource({
        "ADMINISTRADOR,LEITOR,false,true,true",
        "BIBLIOTECARIO,LEITOR,false,true,false",
        "ADMINISTRADOR,ADMINISTRADOR,false,true,false",
        "ADMINISTRADOR,LEITOR,true,true,false",
        "ADMINISTRADOR,LEITOR,false,false,false"
    })
    void indicacaoDeReversaoDeveRespeitarPerfilEstadoERegistroVigente(
            PerfilUsuario perfilOperador, PerfilUsuario perfilAlvo, boolean revertido,
            boolean valorNovo, boolean esperado) {
        prepararOperador(perfilOperador);
        permitirAlvo(perfilAlvo);
        var registro = alteracao(90L, LocalDateTime.of(2026, 11, 28, 10, 0), valorNovo);
        if (revertido) registro.marcarRevertidoPor(equipe);
        when(historico.findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDescIdDesc(LEITOR, UNIDADE))
                .thenReturn(List.of(registro));

        var item = servico().consultarHistorico(OPERADOR, LEITOR).itens().getFirst();

        assertEquals(esperado, item.reversivel());
        assertEquals(revertido, item.revertido());
        assertEquals(revertido ? "REVERTIDA" : "APLICADA", item.status());
        verify(historico, never()).save(any(HistoricoGestaoUsuario.class));
        verify(vinculos, never()).save(any(VinculoUsuarioBiblioteca.class));
    }

    @Test
    void apenasUltimaAlteracaoDoTipoPodeSerOferecidaParaReversao() {
        prepararOperador(PerfilUsuario.ADMINISTRADOR);
        permitirAlvo(PerfilUsuario.LEITOR);
        var nova = alteracao(92L, LocalDateTime.of(2026, 11, 28, 12, 0), true);
        var antiga = alteracao(91L, LocalDateTime.of(2026, 11, 27, 12, 0), true);
        when(historico.findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDescIdDesc(LEITOR, UNIDADE))
                .thenReturn(List.of(nova, antiga));
        var itens = servico().consultarHistorico(OPERADOR, LEITOR).itens();
        assertTrue(itens.get(0).reversivel());
        assertFalse(itens.get(1).reversivel());
    }

    private void prepararUnidade() {
        ReflectionTestUtils.setField(biblioteca, "id", UNIDADE);
        when(bibliotecaAtual.obter()).thenReturn(biblioteca);
    }

    private void prepararOperador(PerfilUsuario perfil) {
        prepararUnidade();
        when(vinculos.findByUsuarioIdAndBibliotecaIdAndAtivoTrue(OPERADOR, UNIDADE))
                .thenReturn(Optional.of(new VinculoUsuarioBiblioteca(equipe, biblioteca, perfil)));
    }

    private void permitirAlvo(PerfilUsuario perfil) {
        when(vinculos.findByUsuarioIdAndBibliotecaId(LEITOR, UNIDADE))
                .thenReturn(Optional.of(new VinculoUsuarioBiblioteca(pessoa, biblioteca, perfil)));
    }

    private HistoricoGestaoUsuario alteracao(Long id, LocalDateTime quando, boolean novo) {
        var registro = new HistoricoGestaoUsuario(biblioteca, pessoa, equipe, TipoAlteracaoGestaoUsuario.STATUS,
                Boolean.toString(!novo), Boolean.toString(novo));
        ReflectionTestUtils.setField(registro, "id", id);
        ReflectionTestUtils.setField(registro, "criadoEm", quando);
        return registro;
    }

    private static Usuario usuario(Long id, String nome) {
        var usuario = new Usuario();
        usuario.setId(id);
        usuario.setNomeUsuario(nome);
        usuario.setAtivo(true);
        return usuario;
    }
}

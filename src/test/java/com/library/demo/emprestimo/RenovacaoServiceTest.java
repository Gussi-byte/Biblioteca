package com.library.demo.emprestimo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.acervo.model.Obra;
import com.library.demo.emprestimo.dto.DecisaoRenovacaoDTO;
import com.library.demo.emprestimo.model.Emprestimo;
import com.library.demo.emprestimo.model.SolicitacaoRenovacao;
import com.library.demo.emprestimo.model.StatusSolicitacaoRenovacao;
import com.library.demo.emprestimo.repository.EmprestimoRepository;
import com.library.demo.emprestimo.repository.SolicitacaoRenovacaoRepository;
import com.library.demo.emprestimo.service.RenovacaoService;
import com.library.demo.notificacao.service.NotificacaoService;
import com.library.demo.reserva.repository.ReservaRepository;
import com.library.demo.usuario.model.Usuario;

@ExtendWith(MockitoExtension.class)
class RenovacaoServiceTest {

    @Mock EmprestimoRepository emprestimos;
    @Mock SolicitacaoRenovacaoRepository pedidos;
    @Mock ReservaRepository reservas;
    @Mock NotificacaoService notificacoes;

    @Test
    void devePersistirObservacaoEInformarLimitesConfigurados() {
        Clock clock = Clock.fixed(Instant.parse("2026-09-22T15:00:00Z"), ZoneOffset.UTC);
        RenovacaoService service = new RenovacaoService(
                emprestimos, pedidos, reservas, notificacoes, clock, 10);
        Emprestimo emprestimo = emprestimo();
        SolicitacaoRenovacao pedido = new SolicitacaoRenovacao(
                emprestimo, LocalDateTime.of(2026, 9, 22, 10, 0));
        ReflectionTestUtils.setField(pedido, "id", 20L);

        emprestimo.registrarAvisoDevolucao(LocalDateTime.of(2026, 9, 22, 11, 0));
        when(pedidos.findById(20L)).thenReturn(Optional.of(pedido));
        when(emprestimos.bloquearPorId(10L)).thenReturn(Optional.of(emprestimo));
        when(pedidos.bloquearPorId(20L)).thenReturn(Optional.of(pedido));

        var resposta = service.aprovar(
                20L, new DecisaoRenovacaoDTO(LocalDate.of(2026, 10, 10), "  Aprovada pela equipe  "));

        assertEquals(StatusSolicitacaoRenovacao.APROVADA, pedido.getStatus());
        assertEquals("Aprovada pela equipe", pedido.getObservacao());
        assertEquals(LocalDate.of(2026, 10, 1), resposta.dataMinimaPermitida());
        assertEquals(LocalDate.of(2026, 10, 10), resposta.dataMaximaPermitida());
        assertNull(emprestimo.getAvisoDevolucaoEnviadoEm());
        verify(notificacoes).notificarRenovacaoAprovada(emprestimo, LocalDate.of(2026, 10, 10));
    }

    private Emprestimo emprestimo() {
        Obra obra = new Obra();
        obra.setId(1L);
        obra.setTitulo("Dom Casmurro");
        Usuario usuario = new Usuario();
        usuario.setId(2L);
        usuario.setNomeUsuario("Leitor");
        Emprestimo emprestimo = new Emprestimo();
        ReflectionTestUtils.setField(emprestimo, "id", 10L);
        emprestimo.setObra(obra);
        emprestimo.setUsuario(usuario);
        emprestimo.setDataEmprestimo(LocalDate.of(2026, 9, 1));
        emprestimo.setDataDevolucaoPrevista(LocalDate.of(2026, 9, 30));
        return emprestimo;
    }
}

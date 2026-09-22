package com.library.demo.emprestimo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.acervo.model.Obra;
import com.library.demo.acervo.model.StatusObra;
import com.library.demo.acervo.repository.ObraRepository;
import com.library.demo.emprestimo.dto.NovoEmprestimoDTO;
import com.library.demo.emprestimo.model.Emprestimo;
import com.library.demo.emprestimo.model.SolicitacaoRenovacao;
import com.library.demo.emprestimo.model.StatusEmprestimo;
import com.library.demo.emprestimo.model.StatusSolicitacaoRenovacao;
import com.library.demo.emprestimo.repository.EmprestimoRepository;
import com.library.demo.emprestimo.repository.SolicitacaoRenovacaoRepository;
import com.library.demo.emprestimo.service.EmprestimoService;
import com.library.demo.notificacao.service.NotificacaoService;
import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class EmprestimoServiceTest {

    @Mock EmprestimoRepository emprestimos;
    @Mock ObraRepository obras;
    @Mock UsuarioRepository usuarios;
    @Mock NotificacaoService notificacoes;
    @Mock SolicitacaoRenovacaoRepository renovacoes;

    private final Clock clock = Clock.fixed(Instant.parse("2026-09-22T15:00:00Z"), ZoneOffset.UTC);
    private EmprestimoService service;

    @BeforeEach
    void preparar() {
        service = new EmprestimoService(emprestimos, obras, usuarios, notificacoes, renovacoes, clock);
    }

    @Test
    void deveBloquearObraAoCriarEmprestimo() {
        Obra obra = obra(1L);
        Usuario usuario = usuario(2L);
        NovoEmprestimoDTO dto = new NovoEmprestimoDTO();
        dto.setObraId(obra.getId());
        dto.setUsuarioId(usuario.getId());
        dto.setDataEmprestimo(LocalDate.of(2026, 9, 22));
        dto.setDataDevolucaoPrevista(LocalDate.of(2026, 10, 6));

        when(obras.findByIdForUpdate(obra.getId())).thenReturn(Optional.of(obra));
        when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
        when(emprestimos.save(any(Emprestimo.class))).thenAnswer(chamada -> chamada.getArgument(0));

        service.criar(dto);

        verify(obras).findByIdForUpdate(obra.getId());
        assertEquals(StatusObra.EMPRESTADO, obra.getStatus());
    }

    @Test
    void deveEncerrarRenovacaoPendenteAoDevolver() {
        Emprestimo emprestimo = emprestimoAtivo(10L);
        SolicitacaoRenovacao pedido = new SolicitacaoRenovacao(
                emprestimo, LocalDateTime.of(2026, 9, 22, 10, 0));

        when(emprestimos.bloquearPorId(10L)).thenReturn(Optional.of(emprestimo));
        when(renovacoes.findByEmprestimoIdAndStatus(10L, StatusSolicitacaoRenovacao.PENDENTE))
                .thenReturn(List.of(pedido));
        when(emprestimos.save(emprestimo)).thenReturn(emprestimo);

        service.devolver(10L);

        assertEquals(StatusEmprestimo.DEVOLVIDO, emprestimo.getStatus());
        assertEquals(StatusObra.DISPONIVEL, emprestimo.getObra().getStatus());
        assertEquals(StatusSolicitacaoRenovacao.REJEITADA, pedido.getStatus());
        assertEquals("Empréstimo devolvido antes da análise da renovação.", pedido.getObservacao());
        verify(notificacoes).notificarRenovacaoRejeitada(emprestimo);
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
        emprestimo.setObra(obra(1L));
        emprestimo.setUsuario(usuario(2L));
        emprestimo.setDataEmprestimo(LocalDate.of(2026, 9, 1));
        emprestimo.setDataDevolucaoPrevista(LocalDate.of(2026, 9, 30));
        return emprestimo;
    }

    private Obra obra(Long id) {
        Obra obra = new Obra();
        obra.setId(id);
        obra.setTitulo("Dom Casmurro");
        obra.setStatus(StatusObra.DISPONIVEL);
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

package com.library.demo.emprestimo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.library.demo.emprestimo.aplicacao.AtendimentoReservaService;
import com.library.demo.emprestimo.aplicacao.EmprestimoService;
import com.library.demo.emprestimo.aplicacao.dto.AtendimentoReservaRequest;
import com.library.demo.emprestimo.aplicacao.dto.AtendimentoReservaResponse;
import com.library.demo.emprestimo.web.controller.EmprestimoRestController;
import com.library.demo.reserva.aplicacao.dto.ReservaResponse;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

/** Confere listagem e retirada de reservas pelo controlador com serviços simulados. */
@ExtendWith(MockitoExtension.class)
class EmprestimoRestControllerTest {

    @Mock
    EmprestimoService emprestimos;
    @Mock
    AtendimentoReservaService atendimentoReservas;
    @Mock
    FachadaUsuarioAutenticado autenticado;

    @InjectMocks
    EmprestimoRestController controller;

    @Test
    void deveListarReservasAprovadasParaRetirada() {
        ReservaResponse reserva = new ReservaResponse(
                21L, StatusReserva.APROVADA, null, null, null, null, null,
                null, 2L, true, 12L, null, null);
        when(atendimentoReservas.listarAprovadas()).thenReturn(List.of(reserva));

        var resposta = controller.reservasAprovadas();

        assertEquals(List.of(reserva), resposta);
        verify(atendimentoReservas).listarAprovadas();
    }

    @Test
    void deveResponderCreatedAoAtenderReserva() {
        AtendimentoReservaRequest dados = new AtendimentoReservaRequest(
                LocalDate.of(2026, 10, 25),
                LocalDate.of(2026, 11, 8),
                null);
        AtendimentoReservaResponse atendimento = new AtendimentoReservaResponse(
                31L, 21L, 13L,
                dados.dataEmprestimo(),
                dados.dataDevolucaoPrevista());
        when(atendimentoReservas.atender(21L, dados)).thenReturn(atendimento);

        var resposta = controller.atenderReserva(21L, dados);

        assertEquals(HttpStatus.CREATED, resposta.getStatusCode());
        assertSame(atendimento, resposta.getBody());
        verify(atendimentoReservas).atender(21L, dados);
    }
}

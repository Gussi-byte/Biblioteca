package com.library.demo.reserva.unitario;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;

import com.library.demo.reserva.aplicacao.ReservaService;
import com.library.demo.reserva.web.controller.ReservaAdminRestController;

/**
 * Contrato defensivo que o binding HTTP rejeita antes de chamar o controller.
 */
class ReservaAdminRestControllerTest {
    @Test
    void criarSemDadosDeveRecusarAntesDeAcionarServico() {
        // Isola o controller para testar sua proteção antes da regra de negócio.
        ReservaService servico = mock(ReservaService.class);
        var controller = new ReservaAdminRestController(servico);

        // A chamada é direta: no HTTP, o Spring pode rejeitar o corpo antes disso.
        assertThrows(IllegalArgumentException.class, () -> controller.criar(null));

        // A entrada inválida não pode chegar ao serviço de reservas.
        verifyNoInteractions(servico);
    }
}

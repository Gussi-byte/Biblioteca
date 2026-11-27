package com.library.demo.reserva.unitario;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;

import com.library.demo.reserva.aplicacao.ReservaService;
import com.library.demo.reserva.web.controller.ReservaRestController;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

/** Confere a recusa de corpo nulo antes de acionar o serviço de reservas. */
class ReservaRestControllerTest {
    @Test
    void criarSemDadosNaoDeveResolverIdentidadeNemPersistirReserva() {
        // Simula as dependências para observar se alguma delas foi acionada.
        var servico = mock(ReservaService.class);
        var autenticado = mock(FachadaUsuarioAutenticado.class);
        var controller = new ReservaRestController(servico, autenticado);

        // Verifica o guarda do método; esta chamada não passa pelo binding HTTP.
        assertThrows(IllegalArgumentException.class, () -> controller.criar(null));

        // Sem dados, não deve buscar a conta nem iniciar a criação de reserva.
        verifyNoInteractions(servico, autenticado);
    }
}

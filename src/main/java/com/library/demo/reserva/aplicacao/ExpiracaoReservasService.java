package com.library.demo.reserva.aplicacao;

import java.time.Clock;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.reserva.persistencia.ReservaRepository;

/** Coordena a expiração nas bibliotecas ativas, públicas ou privadas. */
@Service
public class ExpiracaoReservasService {

    private static final Logger LOG = LoggerFactory.getLogger(ExpiracaoReservasService.class);

    private final ReservaRepository reservas;
    private final ReservaService servicoReserva;
    private final Clock clock;

    public ExpiracaoReservasService(
            ReservaRepository reservas, ReservaService servicoReserva, Clock clock) {
        this.reservas = reservas;
        this.servicoReserva = servicoReserva;
        this.clock = clock;
    }

    public int expirarVencidas() {
        var bibliotecas = reservas.buscarBibliotecasComReservasVencidas(
                StatusReserva.APROVADA, LocalDateTime.now(clock));
        int expiradas = 0;
        for (Long bibliotecaId : bibliotecas) {
            try {
                // A chamada passa pelo proxy: falha e rollback ficam nesta biblioteca.
                expiradas += servicoReserva.expirarVencidasNaBiblioteca(bibliotecaId);
            } catch (RuntimeException falha) {
                LOG.error("Falha ao expirar reservas da biblioteca {} ({}). "
                        + "Nova tentativa no próximo ciclo.", bibliotecaId, falha.getClass().getSimpleName());
            }
        }
        return expiradas;
    }
}

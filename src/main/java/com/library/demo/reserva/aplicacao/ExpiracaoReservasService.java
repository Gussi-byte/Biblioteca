package com.library.demo.reserva.aplicacao;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.data.domain.PageRequest;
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
        LocalDateTime limite = LocalDateTime.now(clock);
        long aposBibliotecaId = 0;
        int expiradas = 0;
        while (true) {
            var bibliotecas = reservas.buscarBibliotecasComReservasVencidas(
                    StatusReserva.APROVADA, limite, aposBibliotecaId, PageRequest.of(0, 100));
            if (bibliotecas.isEmpty()) return expiradas;
            for (Long bibliotecaId : bibliotecas) {
                try {
                    // Proxy abre uma transação limitada; falha não impede as outras unidades.
                    expiradas += servicoReserva.expirarVencidasNaBiblioteca(bibliotecaId);
                } catch (RuntimeException falha) {
                    LOG.error("Falha ao expirar reservas da biblioteca {} ({}). "
                            + "Nova tentativa no próximo ciclo.", bibliotecaId, falha.getClass().getSimpleName());
                }
            }
            // Cursor estável: alterações de status não deslocam a próxima página de unidades.
            aposBibliotecaId = bibliotecas.getLast();
            if (bibliotecas.size() < 100) return expiradas;
        }
    }
}

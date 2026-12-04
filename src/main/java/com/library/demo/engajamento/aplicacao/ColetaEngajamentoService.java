package com.library.demo.engajamento.aplicacao;

import java.time.Clock;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Service;
import com.library.demo.engajamento.configuracao.PropriedadesEngajamento;
import com.library.demo.engajamento.dominio.PaginaEngajamento;
import com.library.demo.engajamento.persistencia.ColetaEngajamentoRepository;

/** Isola falhas de coleta da navegação e interrompe novas tentativas durante indisponibilidade. */
@Service
public class ColetaEngajamentoService {
    private final ColetaEngajamentoRepository repositorio;
    private final PropriedadesEngajamento propriedades;
    private final EstadoColetaEngajamento estado;
    private final Clock relogio;

    public ColetaEngajamentoService(ColetaEngajamentoRepository repositorio, PropriedadesEngajamento propriedades,
            EstadoColetaEngajamento estado, Clock relogio) {
        this.repositorio = repositorio;
        this.propriedades = propriedades;
        this.estado = estado;
        this.relogio = relogio;
    }

    public boolean habilitada() { return propriedades.isHabilitado(); }

    public boolean disponivel() {
        return propriedades.isHabilitado() && estado.coletaDisponivel(relogio.instant());
    }

    public void paginaPublica(PaginaEngajamento pagina) {
        executar(() -> { repositorio.paginaPublica(pagina, relogio.instant()); return true; });
    }

    public Optional<String> paginaAutenticada(PaginaEngajamento pagina, long conta, String visita) {
        return executar(() -> repositorio.paginaAutenticada(pagina, conta, visita, relogio.instant()));
    }

    public void reserva(long conta, String visita) {
        executar(() -> { repositorio.reserva(conta, visita, relogio.instant()); return true; });
    }

    /** Sinal com falha retorna indisponibilidade; o navegador pode tentar novamente com espera progressiva. */
    public Optional<String> atividade(long conta, String visita) {
        if (!propriedades.isHabilitado()) return Optional.empty();
        if (!estado.coletaDisponivel(relogio.instant())) {
            throw new DataAccessResourceFailureException("Coleta de engajamento temporariamente indisponível.");
        }
        try {
            return Optional.of(repositorio.atividade(conta, visita, relogio.instant()));
        } catch (DataAccessException | TransactionException erro) {
            estado.falha(relogio.instant());
            throw new DataAccessResourceFailureException("Não foi possível registrar o sinal de atividade.", erro);
        }
    }

    private <T> Optional<T> executar(Supplier<T> tarefa) {
        if (!disponivel()) return Optional.empty();
        try {
            return Optional.of(tarefa.get());
        } catch (DataAccessException | TransactionException erro) {
            estado.falha(relogio.instant());
            return Optional.empty();
        }
    }
}

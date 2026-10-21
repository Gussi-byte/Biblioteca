package com.library.demo.reserva.aplicacao;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.library.demo.reserva.aplicacao.dto.ReservaResponse;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.usuario.dominio.Usuario;

/**
 * Converte a entidade de reserva em resposta da API e calcula informações
 * temporais dependentes do relógio da aplicação.
 */
@Component
public class ReservaMapper {

    private final Clock clock;

    public ReservaMapper(Clock clock) {
        this.clock = clock;
    }

    public ReservaResponse paraResposta(Reserva reserva) {
        Obra obra = reserva.getObra();
        Usuario usuario = reserva.getUsuario();

        String autor = obra.getAutores() == null || obra.getAutores().isEmpty()
                ? "Autor não informado"
                : obra.getAutores().getFirst().getNome();

        String isbn = obra.getIsbn() == null ? "" : obra.getIsbn();
        String capa = obra.getNomeArquivoCapa() == null ? "" : obra.getNomeArquivoCapa();

        return new ReservaResponse(
                reserva.getId(),
                reserva.getStatus(),
                reserva.getCriadoEm(),
                reserva.getAprovadoEm(),
                reserva.getExpiraEm(),
                reserva.getCanceladoEm(),
                reserva.getRejeitadoEm(),
                reserva.getAtendidoEm(),
                calcularDiasRestantes(reserva),
                reserva.getStatus().permiteCancelamento(),
                reserva.getRegistroAcervo().getId(),
                new ReservaResponse.ObraResumo(
                        obra.getId(),
                        obra.getTitulo(),
                        autor,
                        isbn,
                        capa),
                new ReservaResponse.UsuarioResumo(
                        usuario.getId(),
                        usuario.getNomeUsuario(),
                        usuario.getEmail()));
    }

    /**
     * O prazo de retirada só existe para reservas aprovadas.
     * Reservas pendentes ainda aguardam confirmação administrativa
     * e, portanto, retornam null em diasRestantes.
     */
    private Long calcularDiasRestantes(Reserva reserva) {
        if (!reserva.getStatus().sujeitaExpiracao()
                || reserva.getExpiraEm() == null) {
            return null;
        }

        LocalDateTime agora = LocalDateTime.now(clock);
        Duration restante = Duration.between(agora, reserva.getExpiraEm());

        if (restante.isNegative() || restante.isZero()) {
            return 0L;
        }

        long segundos = restante.toSeconds();
        long segundosPorDia = Duration.ofDays(1).toSeconds();

        return (segundos + segundosPorDia - 1) / segundosPorDia;
    }
}

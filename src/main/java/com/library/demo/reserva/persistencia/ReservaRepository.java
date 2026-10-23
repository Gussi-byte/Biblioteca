package com.library.demo.reserva.persistencia;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;

/**
 * Consultas das filas de reserva, histórico do leitor e reservas que precisam
 * expirar ou receber lembrete.
 */
public interface ReservaRepository extends JpaRepository<Reserva, Long> {

        boolean existsByObraId(Long obraId);

        boolean existsByRegistroAcervoIdAndStatusIn(
                        Long registroAcervoId,
                        Collection<StatusReserva> status);

        Optional<Reserva> findFirstByRegistroAcervoIdAndStatusIn(
                        Long registroAcervoId,
                        Collection<StatusReserva> status);

        boolean existsByUsuarioIdAndRegistroAcervoIdAndStatusIn(
                        Long usuarioId,
                        Long registroAcervoId,
                        Collection<StatusReserva> status);

        @EntityGraph(attributePaths = { "obra", "obra.autores", "usuario" })
        List<Reserva> findAllByBibliotecaIdOrderByCriadoEmDesc(Long bibliotecaId);

        @EntityGraph(attributePaths = { "obra", "obra.autores", "usuario" })
        List<Reserva> findByUsuarioIdAndBibliotecaIdOrderByCriadoEmDesc(
                        Long usuarioId,
                        Long bibliotecaId);

        @EntityGraph(attributePaths = { "obra", "obra.autores", "usuario" })
        Optional<Reserva> findByIdAndUsuarioIdAndBibliotecaId(
                        Long id,
                        Long usuarioId,
                        Long bibliotecaId);

        Optional<Reserva> findByIdAndBibliotecaId(Long id, Long bibliotecaId);

        List<Reserva> findByStatusAndBibliotecaIdAndExpiraEmLessThanEqual(
                        StatusReserva status,
                        Long bibliotecaId,
                        LocalDateTime limite);

        @EntityGraph(attributePaths = { "obra", "usuario" })
        List<Reserva> findByStatusAndExpiraEmAfterAndExpiraEmLessThanEqualAndAvisoExpiracaoEnviadoEmIsNull(
                        StatusReserva status,
                        LocalDateTime inicio,
                        LocalDateTime limite);
}

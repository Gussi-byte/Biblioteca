package com.library.demo.reserva.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.reserva.model.Reserva;
import com.library.demo.reserva.model.StatusReserva;

/**
 * Consultas das filas de reserva, histórico do leitor e reservas que precisam
 * expirar ou receber lembrete.
 */
public interface ReservaRepository extends JpaRepository<Reserva, Long> {

        boolean existsByObraId(Long obraId);

        boolean existsByObraIdAndStatusIn(
                        Long obraId,
                        Collection<StatusReserva> status);

        Optional<Reserva> findFirstByObraIdAndStatusIn(
                        Long obraId,
                        Collection<StatusReserva> status);

        boolean existsByUsuarioIdAndObraIdAndStatusIn(
                        Long usuarioId,
                        Long obraId,
                        Collection<StatusReserva> status);

        @EntityGraph(attributePaths = { "obra", "obra.autores", "usuario" })
        List<Reserva> findAllByOrderByCriadoEmDesc();

        @EntityGraph(attributePaths = { "obra", "obra.autores", "usuario" })
        List<Reserva> findByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);

        @EntityGraph(attributePaths = { "obra", "obra.autores", "usuario" })
        Optional<Reserva> findByIdAndUsuarioId(Long id, Long usuarioId);

        List<Reserva> findByStatusAndExpiraEmLessThanEqual(
                        StatusReserva status,
                        LocalDateTime limite);

        @EntityGraph(attributePaths = { "obra", "usuario" })
        List<Reserva> findByStatusAndExpiraEmAfterAndExpiraEmLessThanEqualAndAvisoExpiracaoEnviadoEmIsNull(
                        StatusReserva status,
                        LocalDateTime inicio,
                        LocalDateTime limite);
}

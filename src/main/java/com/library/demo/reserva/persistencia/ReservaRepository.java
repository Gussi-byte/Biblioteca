package com.library.demo.reserva.persistencia;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.QueryHints;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;

import jakarta.persistence.LockModeType;

/**
 * Consultas das filas de reserva, histórico do leitor e reservas que precisam
 * expirar ou receber lembrete.
 */
public interface ReservaRepository extends JpaRepository<Reserva, Long> {

        @Query("""
                        select r.id as id, r.status as status, r.obra.id as obraId
                        from Reserva r
                        where r.usuario.id = :usuario and r.biblioteca.id = :biblioteca
                          and r.obra.id in :obras and r.status in :status
                        order by r.id desc
                        """)
        List<ReservaVisivel> consultarNoAcervo(
                        @Param("usuario") Long usuario, @Param("biblioteca") Long biblioteca,
                        @Param("obras") Collection<Long> obras, @Param("status") Collection<StatusReserva> status,
                        Pageable limite);

        interface ReservaVisivel {
                Long getId();
                StatusReserva getStatus();
                Long getObraId();
        }

        boolean existsByUsuarioIdAndBibliotecaIdAndStatusIn(
                        Long usuarioId, Long bibliotecaId, Collection<StatusReserva> status);

        void deleteByUsuarioIdAndBibliotecaId(Long usuarioId, Long bibliotecaId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                        select r from Reserva r
                        where r.usuario.id = :usuarioId and r.biblioteca.id = :bibliotecaId
                          and r.status in :estados
                        order by r.id
                        """)
        List<Reserva> bloquearPorUsuarioBibliotecaEStatus(
                        @Param("usuarioId") Long usuarioId, @Param("bibliotecaId") Long bibliotecaId,
                        @Param("estados") Collection<StatusReserva> estados);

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

        @EntityGraph(attributePaths = {
                        "obra", "obra.autores", "usuario", "registroAcervo"
        })
        List<Reserva> findByStatusAndBibliotecaIdOrderByAprovadoEmAsc(
                        StatusReserva status,
                        Long bibliotecaId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @EntityGraph(attributePaths = { "obra", "usuario", "registroAcervo" })
        @Query("""
                        select reserva from Reserva reserva
                        where reserva.id = :id
                          and reserva.biblioteca.id = :bibliotecaId
                        """)
        Optional<Reserva> bloquearPorIdEBiblioteca(
                        @Param("id") Long id,
                        @Param("bibliotecaId") Long bibliotecaId);

        // Somente relações to-one no recorte: collection fetch faria paginação em memória.
        @EntityGraph(attributePaths = { "obra", "usuario", "registroAcervo" })
        @QueryHints(@QueryHint(name = "jakarta.persistence.query.timeout", value = "3000"))
        @Query(value = """
                        select r from Reserva r
                        where r.usuario.id=:usuario and r.biblioteca.id=:biblioteca and r.status in :estados
                        order by r.criadoEm desc, r.id desc
                        """, countQuery = """
                        select count(r) from Reserva r
                        where r.usuario.id=:usuario and r.biblioteca.id=:biblioteca and r.status in :estados
                        """)
        Page<Reserva> consultarPaginaDoUsuario(@Param("usuario") Long usuarioId,
                        @Param("biblioteca") Long bibliotecaId, @Param("estados") Collection<StatusReserva> estados,
                        Pageable pagina);

        @EntityGraph(attributePaths = { "obra", "obra.autores" })
        List<Reserva> findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDesc(
                        Long usuarioId,
                        Long bibliotecaId);

        long countByUsuarioIdAndBibliotecaId(Long usuarioId, Long bibliotecaId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                        select reserva from Reserva reserva
                        where reserva.id = :id
                          and reserva.usuario.id = :usuarioId
                          and reserva.biblioteca.id = :bibliotecaId
                        """)
        Optional<Reserva> bloquearPorIdUsuarioEBiblioteca(
                        @Param("id") Long id,
                        @Param("usuarioId") Long usuarioId,
                        @Param("bibliotecaId") Long bibliotecaId);

        Optional<Reserva> findByIdAndBibliotecaId(Long id, Long bibliotecaId);

        @Query("""
                        select distinct reserva.biblioteca.id from Reserva reserva
                        where reserva.biblioteca.ativa = true
                          and reserva.biblioteca.id > :aposBibliotecaId
                          and reserva.status = :status
                          and reserva.expiraEm <= :limite
                        order by reserva.biblioteca.id
                        """)
        List<Long> buscarBibliotecasComReservasVencidas(
                        @Param("status") StatusReserva status,
                        @Param("limite") LocalDateTime limite,
                        @Param("aposBibliotecaId") Long aposBibliotecaId,
                        Pageable pagina);

        @Query("""
                        select reserva from Reserva reserva
                        where reserva.status = :status
                          and reserva.biblioteca.id = :bibliotecaId
                          and reserva.expiraEm <= :limite
                        order by reserva.id
                        """)
        List<Reserva> findByStatusAndBibliotecaIdAndExpiraEmLessThanEqual(
                        @Param("status") StatusReserva status,
                        @Param("bibliotecaId") Long bibliotecaId,
                        @Param("limite") LocalDateTime limite);

        /** Lote do agendamento; a consulta síncrona acima mantém seu contrato integral. */
        List<Reserva> findTop100ByStatusAndBibliotecaIdAndExpiraEmLessThanEqualOrderByExpiraEmAscIdAsc(
                        StatusReserva status, Long bibliotecaId, LocalDateTime limite);

        @EntityGraph(attributePaths = { "obra", "usuario" })
        List<Reserva> findTop100ByStatusAndExpiraEmAfterAndExpiraEmLessThanEqualAndAvisoExpiracaoEnviadoEmIsNullOrderByExpiraEmAscIdAsc(
                        StatusReserva status,
                        LocalDateTime inicio,
                        LocalDateTime limite);
}

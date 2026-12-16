package com.library.demo.emprestimo.persistencia;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;

import jakarta.persistence.LockModeType;

/**
 * Consultas de empréstimos para gestão, perfil e lembretes. As operações de
 * mudança de estado usam lock pessimista para evitar decisões concorrentes.
 */
public interface EmprestimoRepository extends JpaRepository<Emprestimo, Long> {
        boolean existsByObraId(Long obraId);

        boolean existsByUsuarioIdAndBibliotecaIdAndStatus(
                        Long usuarioId, Long bibliotecaId, StatusEmprestimo status);

        void deleteByUsuarioIdAndBibliotecaId(Long usuarioId, Long bibliotecaId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                        select e from Emprestimo e
                        where e.usuario.id = :usuarioId and e.biblioteca.id = :bibliotecaId
                        order by e.id
                        """)
        List<Emprestimo> bloquearPorUsuarioEBiblioteca(
                        @Param("usuarioId") Long usuarioId, @Param("bibliotecaId") Long bibliotecaId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                        select e from Emprestimo e
                        where e.id = :id and e.biblioteca.id = :bibliotecaId
                        """)
        Optional<Emprestimo> bloquearPorIdEBiblioteca(
                        @Param("id") Long id,
                        @Param("bibliotecaId") Long bibliotecaId);

        @EntityGraph(attributePaths = { "obra", "obra.autores", "usuario", "exemplar" })
        @Query("""
                        select e from Emprestimo e
                        where e.biblioteca.id = :bibliotecaId
                          and (e.status = :ativo
                               or (e.dataDevolucaoReal >= :inicioMes
                                   and e.dataDevolucaoReal < :proximoMes))
                        order by e.dataEmprestimo desc, e.id desc
                        """)
        List<Emprestimo> consultarFilaAdministrativa(
                        @Param("bibliotecaId") Long bibliotecaId,
                        @Param("ativo") StatusEmprestimo ativo,
                        @Param("inicioMes") LocalDate inicioMes,
                        @Param("proximoMes") LocalDate proximoMes);

        @EntityGraph(attributePaths = { "obra", "obra.autores" })
        List<Emprestimo> findDistinctByUsuarioIdAndBibliotecaIdOrderByDataEmprestimoDescIdDesc(
                        Long usuarioId,
                        Long bibliotecaId);

        @EntityGraph(attributePaths = { "obra", "obra.autores" })
        List<Emprestimo> findTop20DistinctByUsuarioIdAndBibliotecaIdOrderByDataEmprestimoDescIdDesc(
                        Long usuarioId,
                        Long bibliotecaId);

        long countByUsuarioIdAndBibliotecaId(Long usuarioId, Long bibliotecaId);

        boolean existsByExemplarIdAndStatus(
                        Long exemplarId,
                        StatusEmprestimo status);

        @EntityGraph(attributePaths = { "obra", "usuario" })
        List<Emprestimo> findTop100ByStatusAndDataDevolucaoPrevistaBetweenAndAvisoDevolucaoEnviadoEmIsNullOrderByDataDevolucaoPrevistaAscIdAsc(
                        StatusEmprestimo status,
                        LocalDate inicio,
                        LocalDate limite);
}

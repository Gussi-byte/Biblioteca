package com.library.demo.emprestimo.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.emprestimo.model.Emprestimo;
import com.library.demo.emprestimo.model.StatusEmprestimo;

import jakarta.persistence.LockModeType;

/**
 * Consultas de empréstimos para gestão, perfil e lembretes. As operações de
 * mudança de estado usam lock pessimista para evitar decisões concorrentes.
 */
public interface EmprestimoRepository extends JpaRepository<Emprestimo, Long> {
        boolean existsByObraId(Long obraId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("select e from Emprestimo e where e.id=:id")
        Optional<Emprestimo> bloquearPorId(@Param("id") Long id);

        List<Emprestimo> findAllByOrderByDataEmprestimoDescIdDesc();

        @EntityGraph(attributePaths = { "obra", "obra.autores" })
        List<Emprestimo> findDistinctByUsuarioIdOrderByDataEmprestimoDescIdDesc(Long usuarioId);

        boolean existsByObraIdAndStatus(
                        Long obraId,
                        StatusEmprestimo status);

        @EntityGraph(attributePaths = { "obra", "usuario" })
        List<Emprestimo> findByStatusAndDataDevolucaoPrevistaBetweenAndAvisoDevolucaoEnviadoEmIsNull(
                        StatusEmprestimo status,
                        LocalDate inicio,
                        LocalDate limite);
}

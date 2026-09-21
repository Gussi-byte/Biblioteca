package com.library.demo.emprestimo.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.emprestimo.model.Emprestimo;
import com.library.demo.emprestimo.model.StatusEmprestimo;

public interface EmprestimoRepository extends JpaRepository<Emprestimo, Long> {

        List<Emprestimo> findAllByOrderByDataEmprestimoDescIdDesc();

        boolean existsByObraIdAndStatus(
                        Long obraId,
                        StatusEmprestimo status);

        @EntityGraph(attributePaths = { "obra", "usuario" })
        List<Emprestimo> findByStatusAndDataDevolucaoPrevistaBetweenAndAvisoDevolucaoEnviadoEmIsNull(
                        StatusEmprestimo status,
                        LocalDate inicio,
                        LocalDate limite);
}

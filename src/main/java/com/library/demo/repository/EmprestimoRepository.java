package com.library.demo.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.library.demo.model.Emprestimo;
import com.library.demo.model.StatusEmprestimo;

public interface EmprestimoRepository extends JpaRepository<Emprestimo, Long> {
    List<Emprestimo> findAllByOrderByDataEmprestimoDescIdDesc();
    boolean existsByObraIdAndStatus(Long obraId, StatusEmprestimo status);
}

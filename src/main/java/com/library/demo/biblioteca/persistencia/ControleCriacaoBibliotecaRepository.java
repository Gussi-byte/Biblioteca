package com.library.demo.biblioteca.persistencia;

import com.library.demo.biblioteca.dominio.ControleCriacaoBiblioteca;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ControleCriacaoBibliotecaRepository extends JpaRepository<ControleCriacaoBiblioteca, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ControleCriacaoBiblioteca c where c.id = 1")
    ControleCriacaoBiblioteca bloquear();
}

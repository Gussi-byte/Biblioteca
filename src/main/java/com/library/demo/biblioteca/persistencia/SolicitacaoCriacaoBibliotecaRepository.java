package com.library.demo.biblioteca.persistencia;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import com.library.demo.biblioteca.dominio.SolicitacaoCriacaoBiblioteca;

/** Fila de pedidos pendentes; a constraint no banco também protege envios concorrentes. */
public interface SolicitacaoCriacaoBibliotecaRepository extends JpaRepository<SolicitacaoCriacaoBiblioteca, UUID> {
    boolean existsBySolicitanteId(Long solicitanteId);

    @EntityGraph(attributePaths = "horarios")
    Optional<SolicitacaoCriacaoBiblioteca> findBySolicitanteId(Long solicitanteId);
}

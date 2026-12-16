package com.library.demo.biblioteca.persistencia;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.library.demo.biblioteca.dominio.EstadoSolicitacaoBiblioteca;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import com.library.demo.biblioteca.dominio.SolicitacaoCriacaoBiblioteca;

/** Fila de pedidos pendentes; a constraint no banco também protege envios concorrentes. */
public interface SolicitacaoCriacaoBibliotecaRepository extends JpaRepository<SolicitacaoCriacaoBiblioteca, UUID> {
    @Modifying
    @Query("delete from SolicitacaoCriacaoBiblioteca p where p.id in :ids and p.decididoEm <= :limite")
    void excluirEncerrados(@Param("ids") Collection<UUID> ids,
        @Param("limite") Instant limite);
    @Query("select p.id from SolicitacaoCriacaoBiblioteca p where p.estado <> com.library.demo.biblioteca.dominio.EstadoSolicitacaoBiblioteca.CANCELADA "
        + "and ((p.avisoSuporteEm is null and p.criadoEm >= :limite) or "
        + "(p.avisoSuporteEm is not null and p.avisoResultadoEm is null and p.decididoEm >= :limite)) order by p.criadoEm, p.id")
    List<UUID> avisos(@Param("limite") Instant limite,
        Pageable pagina);
    @EntityGraph(attributePaths = "solicitante")
    @Query("select p from SolicitacaoCriacaoBiblioteca p where p.estado = :estado and p.criadoEm > :limite order by p.criadoEm, p.id")
    Page<SolicitacaoCriacaoBiblioteca> pendentesVigentes(
        @Param("estado") EstadoSolicitacaoBiblioteca estado,
        @Param("limite") Instant limite,
        Pageable pagina);
    boolean existsBySolicitanteIdAndEstado(Long solicitanteId, EstadoSolicitacaoBiblioteca estado);
    long countByEstado(EstadoSolicitacaoBiblioteca estado);
    long countBySolicitanteIdAndCriadoEmAfter(Long solicitanteId, Instant instante);
    Optional<SolicitacaoCriacaoBiblioteca> findBySolicitanteIdAndChaveEnvio(Long contaId, UUID chave);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from SolicitacaoCriacaoBiblioteca p where p.id = :id")
    Optional<SolicitacaoCriacaoBiblioteca> bloquear(@Param("id") UUID id);
    @Query("select p.id from SolicitacaoCriacaoBiblioteca p where p.estado = :estado and p.criadoEm <= :limite order by p.criadoEm, p.id")
    List<UUID> vencidos(@Param("estado") EstadoSolicitacaoBiblioteca estado,
        @Param("limite") Instant limite, Pageable pagina);
    @Query("select p.id from SolicitacaoCriacaoBiblioteca p where p.decididoEm <= :limite order by p.decididoEm, p.id")
    List<UUID> encerrados(@Param("limite") Instant limite, Pageable pagina);

    @EntityGraph(attributePaths = "horarios")
    @Query("select p from SolicitacaoCriacaoBiblioteca p where p.solicitante.id = :solicitanteId and p.estado = com.library.demo.biblioteca.dominio.EstadoSolicitacaoBiblioteca.PENDENTE")
    Optional<SolicitacaoCriacaoBiblioteca> findBySolicitanteId(@Param("solicitanteId") Long solicitanteId);
}

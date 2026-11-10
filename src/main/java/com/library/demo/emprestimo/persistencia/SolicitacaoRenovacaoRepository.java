package com.library.demo.emprestimo.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.emprestimo.dominio.SolicitacaoRenovacao;
import com.library.demo.emprestimo.dominio.StatusSolicitacaoRenovacao;

import jakarta.persistence.LockModeType;

/** Persistência e filas de análise dos pedidos de renovação. */
public interface SolicitacaoRenovacaoRepository extends JpaRepository<SolicitacaoRenovacao, Long> {
    boolean existsByEmprestimoId(Long emprestimoId);

    void deleteByEmprestimoUsuarioIdAndEmprestimoBibliotecaId(Long usuarioId, Long bibliotecaId);

    @Query("""
            select distinct s.emprestimo.id
            from SolicitacaoRenovacao s
            where s.emprestimo.biblioteca.id = :bibliotecaId
            """)
    List<Long> findEmprestimoIdsComHistoricoByBibliotecaId(
            @Param("bibliotecaId") Long bibliotecaId);

    boolean existsByEmprestimoIdAndStatus(Long emprestimoId, StatusSolicitacaoRenovacao status);

    List<SolicitacaoRenovacao> findByEmprestimoIdAndStatus(
            Long emprestimoId, StatusSolicitacaoRenovacao status);

    @EntityGraph(attributePaths = { "emprestimo", "emprestimo.obra", "emprestimo.usuario" })
    List<SolicitacaoRenovacao> findByStatusAndEmprestimoBibliotecaIdOrderBySolicitadoEmAsc(
            StatusSolicitacaoRenovacao status,
            Long bibliotecaId);

    @EntityGraph(attributePaths = { "emprestimo", "emprestimo.obra" })
    List<SolicitacaoRenovacao> findByEmprestimoUsuarioIdAndEmprestimoBibliotecaIdOrderBySolicitadoEmDesc(
            Long usuarioId,
            Long bibliotecaId);

    Optional<SolicitacaoRenovacao> findByIdAndEmprestimoBibliotecaId(
            Long id,
            Long bibliotecaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select s from SolicitacaoRenovacao s
            where s.id = :id and s.emprestimo.biblioteca.id = :bibliotecaId
            """)
    Optional<SolicitacaoRenovacao> bloquearPorIdEBiblioteca(
            @Param("id") Long id,
            @Param("bibliotecaId") Long bibliotecaId);
}

package com.library.demo.acervo.persistencia;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.dominio.SituacaoRegistroAcervo;

import jakarta.persistence.LockModeType;

/** Persistência dos vínculos de edições com uma biblioteca. */
public interface RegistroAcervoRepository
        extends JpaRepository<RegistroAcervo, Long> {

    Optional<RegistroAcervo> findByObraLegadaIdAndBibliotecaId(
            Long obraLegadaId,
            Long bibliotecaId);

    Optional<RegistroAcervo> findByIdAndBibliotecaId(
            Long id,
            Long bibliotecaId);

    boolean existsByEdicaoIdAndBibliotecaId(
            Long edicaoId,
            Long bibliotecaId);

    long countByBibliotecaIdAndSituacao(
            Long bibliotecaId,
            SituacaoRegistroAcervo situacao);

    @Query("""
            select r.biblioteca.id as bibliotecaId, count(r.id) as quantidade
            from RegistroAcervo r
            where r.biblioteca.id in :bibliotecaIds and r.situacao = :situacao
            group by r.biblioteca.id
            """)
    List<ContagemPorBiblioteca> contarPorBibliotecasESituacao(
            @Param("bibliotecaIds") Collection<Long> bibliotecaIds,
            @Param("situacao") SituacaoRegistroAcervo situacao);

    interface ContagemPorBiblioteca {
        Long getBibliotecaId();
        long getQuantidade();
    }

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select r from RegistroAcervo r
            where r.obraLegada.id = :obraId
              and r.biblioteca.id = :bibliotecaId
            """)
    Optional<RegistroAcervo> bloquearPorObraLegadaEBiblioteca(
            @Param("obraId") Long obraId,
            @Param("bibliotecaId") Long bibliotecaId);
}

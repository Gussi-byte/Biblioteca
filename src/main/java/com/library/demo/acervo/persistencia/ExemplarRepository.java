package com.library.demo.acervo.persistencia;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.acervo.dominio.Exemplar;

import jakarta.persistence.LockModeType;

/** Persistência das cópias físicas pertencentes a uma biblioteca. */
public interface ExemplarRepository extends JpaRepository<Exemplar, Long> {

    Optional<Exemplar> findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
            Long registroAcervoId,
            Long bibliotecaId);

    boolean existsByBibliotecaIdAndCodigoTomboIgnoreCase(
            Long bibliotecaId,
            String codigoTombo);

    boolean existsByBibliotecaIdAndCodigoTomboIgnoreCaseAndIdNot(
            Long bibliotecaId,
            String codigoTombo,
            Long id);

    long countByRegistroAcervoIdAndBibliotecaId(
            Long registroAcervoId,
            Long bibliotecaId);

    List<Exemplar> findAllByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
            Long registroAcervoId,
            Long bibliotecaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select e from Exemplar e
            where e.registroAcervo.id = :registroId
              and e.biblioteca.id = :bibliotecaId
            order by e.id
            """)
    List<Exemplar> bloquearPorRegistroEBiblioteca(
            @Param("registroId") Long registroId,
            @Param("bibliotecaId") Long bibliotecaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select e from Exemplar e
            where e.id = :id and e.biblioteca.id = :bibliotecaId
            """)
    Optional<Exemplar> bloquearPorIdEBiblioteca(
            @Param("id") Long id,
            @Param("bibliotecaId") Long bibliotecaId);
}

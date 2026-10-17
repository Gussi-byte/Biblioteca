package com.library.demo.acervo.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.acervo.model.Exemplar;

/** Persistência das cópias físicas pertencentes a uma biblioteca. */
public interface ExemplarRepository extends JpaRepository<Exemplar, Long> {

    Optional<Exemplar> findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
            Long registroAcervoId,
            Long bibliotecaId);

    boolean existsByBibliotecaIdAndCodigoTomboIgnoreCase(
            Long bibliotecaId,
            String codigoTombo);

    long countByRegistroAcervoIdAndBibliotecaId(
            Long registroAcervoId,
            Long bibliotecaId);

    List<Exemplar> findAllByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
            Long registroAcervoId,
            Long bibliotecaId);
}

package com.library.demo.acervo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.acervo.model.RegistroAcervo;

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
}

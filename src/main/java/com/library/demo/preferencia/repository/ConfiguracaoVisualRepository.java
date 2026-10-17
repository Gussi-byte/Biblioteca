package com.library.demo.preferencia.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.preferencia.model.ConfiguracaoVisual;

/** Persiste a configuração visual de cada biblioteca. */
public interface ConfiguracaoVisualRepository
        extends JpaRepository<ConfiguracaoVisual, Long> {

    Optional<ConfiguracaoVisual> findByBiblioteca_Id(Long bibliotecaId);
}

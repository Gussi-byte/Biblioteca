package com.library.demo.preferencia.persistencia;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.preferencia.dominio.ConfiguracaoVisual;

/** Persiste a configuração visual de cada biblioteca. */
public interface ConfiguracaoVisualRepository
        extends JpaRepository<ConfiguracaoVisual, Long> {

    Optional<ConfiguracaoVisual> findByBiblioteca_Id(Long bibliotecaId);
}

package com.library.demo.preferencia.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.preferencia.model.ConfiguracaoVisual;

/** Persiste a configuração visual global usada pelas páginas do sistema. */
public interface ConfiguracaoVisualRepository
        extends JpaRepository<ConfiguracaoVisual, Long> {
}

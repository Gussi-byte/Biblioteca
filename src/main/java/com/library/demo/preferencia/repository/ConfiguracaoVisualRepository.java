package com.library.demo.preferencia.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.preferencia.model.ConfiguracaoVisual;

public interface ConfiguracaoVisualRepository
        extends JpaRepository<ConfiguracaoVisual, Long> {
}

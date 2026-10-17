package com.library.demo.acervo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.acervo.model.ObraBibliografica;

/** Persistência das identidades bibliográficas compartilhadas. */
public interface ObraBibliograficaRepository
        extends JpaRepository<ObraBibliografica, Long> {
}

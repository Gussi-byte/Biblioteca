package com.library.demo.biblioteca.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.biblioteca.model.Biblioteca;

/** Acesso às instituições cadastradas e à biblioteca selecionável por slug. */
public interface BibliotecaRepository extends JpaRepository<Biblioteca, Long> {

    Optional<Biblioteca> findBySlug(String slug);

    Optional<Biblioteca> findBySlugAndAtivaTrue(String slug);

    boolean existsBySlug(String slug);
}

package com.library.demo.biblioteca.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;

/** Acesso às instituições cadastradas e à biblioteca selecionável por slug. */
public interface BibliotecaRepository extends JpaRepository<Biblioteca, Long> {

    Optional<Biblioteca> findBySlug(String slug);

    Optional<Biblioteca> findBySlugAndAtivaTrue(String slug);

    Optional<Biblioteca> findBySlugAndAtivaTrueAndVisibilidade(
            String slug,
            VisibilidadeBiblioteca visibilidade);

    List<Biblioteca> findAllByAtivaTrueAndVisibilidadeOrderByNomeAsc(
            VisibilidadeBiblioteca visibilidade);

    boolean existsBySlug(String slug);
}

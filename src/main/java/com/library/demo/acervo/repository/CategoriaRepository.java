package com.library.demo.acervo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.acervo.model.Categoria;

/** Acesso a categorias e resolução por nome sem diferenciar caixa. */
public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    Optional<Categoria> findByNomeIgnoreCase(String nome);
}

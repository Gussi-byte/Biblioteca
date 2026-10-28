package com.library.demo.catalogo.persistencia;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.catalogo.dominio.Categoria;

/** Acesso a categorias e resolução por nome sem diferenciar caixa. */
public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    Optional<Categoria> findByNomeIgnoreCase(String nome);
}

package com.library.demo.acervo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.acervo.model.Edicao;

/** Persistência das edições do catálogo bibliográfico compartilhado. */
public interface EdicaoRepository extends JpaRepository<Edicao, Long> {
}

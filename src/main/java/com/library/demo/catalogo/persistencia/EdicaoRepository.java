package com.library.demo.catalogo.persistencia;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.catalogo.dominio.Edicao;

/** Persistência das edições do catálogo bibliográfico compartilhado. */
public interface EdicaoRepository extends JpaRepository<Edicao, Long> {

    List<Edicao> findAllByObraBibliograficaIdOrderByAnoPublicacaoDescIdAsc(
            Long obraBibliograficaId);
}

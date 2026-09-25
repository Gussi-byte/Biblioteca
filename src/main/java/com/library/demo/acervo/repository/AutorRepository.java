package com.library.demo.acervo.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.library.demo.acervo.model.Autor;

/** Acesso a autores, incluindo a busca usada para evitar nomes duplicados. */
public interface AutorRepository extends JpaRepository<Autor, Long> {
    Optional<Autor> findByNomeIgnoreCase(String nome);
}

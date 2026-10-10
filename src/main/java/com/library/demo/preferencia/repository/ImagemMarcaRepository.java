package com.library.demo.preferencia.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.preferencia.model.ImagemMarca;

/** Persiste as imagens disponíveis na identidade visual da biblioteca. */
public interface ImagemMarcaRepository extends JpaRepository<ImagemMarca, String> {
}

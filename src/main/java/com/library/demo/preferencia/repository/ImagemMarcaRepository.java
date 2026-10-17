package com.library.demo.preferencia.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.preferencia.model.ImagemMarca;

/** Persiste as imagens disponíveis na identidade visual da biblioteca. */
public interface ImagemMarcaRepository extends JpaRepository<ImagemMarca, String> {

    List<ImagemMarca> findAllByBiblioteca_Id(Long bibliotecaId);
}

package com.library.demo.preferencia.persistencia;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.preferencia.dominio.ImagemMarca;

/** Persiste as imagens disponíveis na identidade visual da biblioteca. */
public interface ImagemMarcaRepository extends JpaRepository<ImagemMarca, String> {

    @org.springframework.data.jpa.repository.Query("select distinct i.biblioteca from ImagemMarca i where i.url = :url")
    List<com.library.demo.biblioteca.dominio.Biblioteca> bibliotecasDaImagem(
            @org.springframework.data.repository.query.Param("url") String url);

    List<ImagemMarca> findAllByBiblioteca_Id(Long bibliotecaId);
}

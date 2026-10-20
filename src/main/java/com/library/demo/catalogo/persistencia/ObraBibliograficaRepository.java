package com.library.demo.catalogo.persistencia;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.catalogo.dominio.ObraBibliografica;

/** Persistência das identidades bibliográficas compartilhadas. */
public interface ObraBibliograficaRepository
        extends JpaRepository<ObraBibliografica, Long> {

    @Query(
            value = """
                    select distinct obra
                    from ObraBibliografica obra
                    left join obra.autores autor
                    left join obra.categorias categoria
                    where :termo is null
                       or lower(obra.titulo) like lower(concat('%', :termo, '%'))
                       or lower(autor.nome) like lower(concat('%', :termo, '%'))
                       or lower(categoria.nome) like lower(concat('%', :termo, '%'))
                    order by obra.titulo asc, obra.id asc
                    """,
            countQuery = """
                    select count(distinct obra.id)
                    from ObraBibliografica obra
                    left join obra.autores autor
                    left join obra.categorias categoria
                    where :termo is null
                       or lower(obra.titulo) like lower(concat('%', :termo, '%'))
                       or lower(autor.nome) like lower(concat('%', :termo, '%'))
                       or lower(categoria.nome) like lower(concat('%', :termo, '%'))
                    """)
    Page<ObraBibliografica> buscar(
            @Param("termo") String termo,
            Pageable paginacao);
}

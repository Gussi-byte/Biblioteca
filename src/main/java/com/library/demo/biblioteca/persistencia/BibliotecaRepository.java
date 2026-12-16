package com.library.demo.biblioteca.persistencia;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;

/** Acesso às instituições cadastradas e à biblioteca selecionável por slug. */
public interface BibliotecaRepository extends JpaRepository<Biblioteca, Long> {

    Optional<Biblioteca> findBySlugAndAtivaTrue(String slug);
    @EntityGraph(attributePaths = "horarios")
    @Query("select b from Biblioteca b where b.ativa = true and b.visibilidade = :visibilidade and exists "
            + "(select v.id from VinculoUsuarioBiblioteca v where v.biblioteca = b and v.usuario.id = :conta and v.ativo = true) order by b.nome, b.id")
    List<Biblioteca> privadasAutorizadas(@Param("conta") Long conta,
            @Param("visibilidade") VisibilidadeBiblioteca visibilidade);

    Optional<Biblioteca> findBySlugAndAtivaTrueAndVisibilidade(
            String slug,
            VisibilidadeBiblioteca visibilidade);

    @EntityGraph(attributePaths = "horarios")
    List<Biblioteca> findAllByAtivaTrueAndVisibilidadeOrderByNomeAsc(
            VisibilidadeBiblioteca visibilidade);

    /** Filtros parametrizados e paginação no banco, incluindo instituições privadas/inativas. */
    @Query("""
            select b from Biblioteca b
            where (:visibilidade is null or b.visibilidade = :visibilidade)
              and (:ativa is null or b.ativa = :ativa)
              and (lower(b.nome) like :busca escape '!' or lower(coalesce(b.cidade, '')) like :busca escape '!')
            """)
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "proprietario")
    Page<Biblioteca> consultarAdministracao(@Param("visibilidade") VisibilidadeBiblioteca visibilidade,
            @Param("ativa") Boolean ativa, @Param("busca") String busca, Pageable pagina);

    /** Totais da rede inteira, sem carregar entidades nem variar com a página filtrada. */
    @Query("""
            select count(b) as total,
                   coalesce(sum(case when b.visibilidade = :publica then 1 else 0 end), 0) as publicas,
                   coalesce(sum(case when b.ativa = true then 1 else 0 end), 0) as ativas
            from Biblioteca b
            """)
    ResumoBibliotecas resumirAdministracao(@Param("publica") VisibilidadeBiblioteca publica);

}

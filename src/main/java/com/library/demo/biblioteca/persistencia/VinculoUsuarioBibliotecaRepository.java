package com.library.demo.biblioteca.persistencia;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.usuario.dominio.PerfilUsuario;

/** Consulta os acessos institucionais disponíveis para cada usuário. */
public interface VinculoUsuarioBibliotecaRepository
        extends JpaRepository<VinculoUsuarioBiblioteca, Long> {

    Optional<VinculoUsuarioBiblioteca> findByUsuarioIdAndBibliotecaId(
            Long usuarioId,
            Long bibliotecaId);

    Optional<VinculoUsuarioBiblioteca> findByUsuarioIdAndBibliotecaIdAndAtivoTrue(
            Long usuarioId,
            Long bibliotecaId);

    @EntityGraph(attributePaths = "biblioteca")
    List<VinculoUsuarioBiblioteca> findByUsuarioIdAndAtivoTrueOrderByBibliotecaNome(
            Long usuarioId);

    boolean existsByUsuarioIdAndBibliotecaIdAndAtivoTrue(
            Long usuarioId,
            Long bibliotecaId);

    long countByUsuarioId(Long usuarioId);

    @EntityGraph(attributePaths = "usuario")
    List<VinculoUsuarioBiblioteca> findByBibliotecaIdAndAtivoTrueOrderByUsuarioNomeUsuario(
            Long bibliotecaId);

    @EntityGraph(attributePaths = "usuario")
    @Query("""
            select v from VinculoUsuarioBiblioteca v join v.usuario u
            where v.biblioteca.id = :bibliotecaId
              and (:perfil is null or v.perfil = :perfil)
              and (:ativo is null
                   or (:ativo = true and v.ativo = true and u.ativo = true)
                   or (:ativo = false and (v.ativo = false or u.ativo = false)))
              and cast(function('translate',
                    lower(concat(u.nomeUsuario, ' ', u.email, ' ', coalesce(u.telefone, ''))),
                    'áàâãäéèêëíìîïóòôõöúùûüçÁÀÂÃÄÉÈÊËÍÌÎÏÓÒÔÕÖÚÙÛÜÇ',
                    'aaaaaeeeeiiiiooooouuuucaaaaaeeeeiiiiooooouuuuc') as String) like :busca escape '!'
            order by lower(u.nomeUsuario), u.id
            """)
    Page<VinculoUsuarioBiblioteca> consultarGestao(
            @Param("bibliotecaId") Long bibliotecaId,
            @Param("busca") String busca,
            @Param("perfil") @Nullable PerfilUsuario perfil,
            @Param("ativo") @Nullable Boolean ativo,
            Pageable pagina);

    @Query("""
            select count(v) as total,
                   coalesce(sum(case when v.ativo = true and v.usuario.ativo = true then 1 else 0 end), 0) as ativos,
                   coalesce(sum(case when v.perfil in :equipe then 1 else 0 end), 0) as equipe
            from VinculoUsuarioBiblioteca v where v.biblioteca.id = :bibliotecaId
            """)
    ResumoGestao resumirGestao(@Param("bibliotecaId") Long bibliotecaId,
            @Param("equipe") Collection<PerfilUsuario> equipe);

    interface ResumoGestao {
        long getTotal();
        long getAtivos();
        long getEquipe();
    }

}

package com.library.demo.biblioteca.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;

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
    List<VinculoUsuarioBiblioteca> findByBibliotecaIdOrderByUsuarioNomeUsuario(
            Long bibliotecaId);

}

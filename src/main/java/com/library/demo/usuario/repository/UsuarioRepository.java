package com.library.demo.usuario.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.usuario.model.Usuario;

public interface UsuarioRepository
        extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    Optional<Usuario> findByNomeUsuarioIgnoreCase(
            String nomeUsuario
    );

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByNomeUsuarioIgnoreCase(
            String nomeUsuario
    );
}
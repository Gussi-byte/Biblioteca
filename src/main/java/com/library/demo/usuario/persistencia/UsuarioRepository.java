package com.library.demo.usuario.persistencia;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.usuario.dominio.Usuario;

/** Busca contas pelas identidades local e Google e verifica unicidade. */
public interface UsuarioRepository
        extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    Optional<Usuario> findByGoogleSubject(String googleSubject);

    Optional<Usuario> findByNomeUsuarioIgnoreCase(
            String nomeUsuario
    );

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByNomeUsuarioIgnoreCase(
            String nomeUsuario
    );

    boolean existsByNomeUsuarioIgnoreCaseAndIdNot(
            String nomeUsuario,
            Long id
    );

    default Optional<Usuario> findByIdentidade(String identidade) {
        return findByEmailIgnoreCase(identidade)
                .or(() -> findByGoogleSubject(identidade));
    }
}

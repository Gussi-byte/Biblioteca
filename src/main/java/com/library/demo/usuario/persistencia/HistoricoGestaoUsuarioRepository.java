package com.library.demo.usuario.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.usuario.dominio.HistoricoGestaoUsuario;

public interface HistoricoGestaoUsuarioRepository
        extends JpaRepository<HistoricoGestaoUsuario, Long> {

    @EntityGraph(attributePaths = { "operador", "revertidoPor" })
    List<HistoricoGestaoUsuario> findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDescIdDesc(
            Long usuarioId,
            Long bibliotecaId);

    @EntityGraph(attributePaths = { "usuario", "operador", "revertidoPor" })
    Optional<HistoricoGestaoUsuario> findByIdAndUsuarioIdAndBibliotecaId(
            Long id,
            Long usuarioId,
            Long bibliotecaId);

    long countByUsuarioIdAndBibliotecaId(Long usuarioId, Long bibliotecaId);

    void deleteByUsuarioIdAndBibliotecaId(Long usuarioId, Long bibliotecaId);

    boolean existsByUsuarioIdOrOperadorIdOrRevertidoPorId(
            Long usuarioId,
            Long operadorId,
            Long revertidoPorId);
}

package com.library.demo.notificacao.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.notificacao.modelo.Notificacao;

/** Consultas da caixa de notificações sempre segmentadas por usuário. */
public interface RepositorioNotificacao
                extends JpaRepository<Notificacao, Long> {

        List<Notificacao> findTop20ByUsuarioIdOrderByCriadoEmDesc(
                        Long usuarioId);

        long countByUsuarioIdAndLidaFalse(
                        Long usuarioId);

        Optional<Notificacao> findByIdAndUsuarioId(
                        Long id,
                        Long usuarioId);

        List<Notificacao> findByUsuarioIdAndLidaFalseOrderByCriadoEmDesc(
                        Long usuarioId);
}

package com.library.demo.notificacao.persistencia;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.notificacao.dominio.Notificacao;
import com.library.demo.notificacao.dominio.TipoNotificacao;

/** Consultas e comandos da caixa pessoal sempre segmentados por usuário. */
public interface RepositorioNotificacao extends JpaRepository<Notificacao, Long> {
    List<ResumoNotificacao> findTop20ByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);

    long countByUsuarioIdAndLidaFalse(Long usuarioId);

    Optional<Notificacao> findByIdAndUsuarioId(Long id, Long usuarioId);

    @Query("""
            select n.id as id, n.tipo as tipo, n.titulo as titulo, n.mensagem as mensagem,
                   n.link as link, n.lida as lida, n.criadoEm as criadoEm, n.lidaEm as lidaEm
              from Notificacao n where n.id = :id and n.usuario.id = :usuarioId
            """)
    Optional<ResumoNotificacao> consultarResumoPorIdEUsuario(@Param("id") Long id,
            @Param("usuarioId") Long usuarioId);

    // Flush inclui pendências da transação externa; não destacar outras entidades com clear global.
    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("""
            update Notificacao n set n.lida = true, n.lidaEm = :instante
             where n.usuario.id = :usuarioId and n.lida = false
            """)
    int marcarNaoLidasDoUsuario(@Param("usuarioId") Long usuarioId,
            @Param("instante") LocalDateTime instante);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("""
            update Notificacao n set n.lida = true, n.lidaEm = :instante
             where n.id = :id and n.usuario.id = :usuarioId and n.lida = false
            """)
    int marcarNaoLidaDoUsuario(@Param("id") Long id, @Param("usuarioId") Long usuarioId,
            @Param("instante") LocalDateTime instante);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("delete from Notificacao n where n.usuario.id = :usuarioId")
    void deleteByUsuarioId(@Param("usuarioId") Long usuarioId);

    /** Projeção fechada: releitura do banco sem reutilizar estado obsoleto da entidade após bulk. */
    interface ResumoNotificacao {
        Long getId();
        TipoNotificacao getTipo();
        String getTitulo();
        String getMensagem();
        String getLink();
        Boolean getLida();
        LocalDateTime getCriadoEm();
        LocalDateTime getLidaEm();
    }
}

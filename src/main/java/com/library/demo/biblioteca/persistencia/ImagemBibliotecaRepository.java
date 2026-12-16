package com.library.demo.biblioteca.persistencia;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.library.demo.biblioteca.dominio.ImagemBiblioteca;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ImagemBibliotecaRepository extends JpaRepository<ImagemBiblioteca, UUID> {
    Optional<ImagemBiblioteca> findBySolicitacaoId(UUID solicitacaoId);
    Optional<ImagemBiblioteca> findByBibliotecaId(Long bibliotecaId);
    boolean existsBySolicitacaoId(UUID solicitacaoId);
    boolean existsByBibliotecaId(Long bibliotecaId);
    @Query(value = "select coalesce(sum(octet_length(conteudo)), 0) from imagens_biblioteca", nativeQuery = true)
    long somarBytes();
    @Query("select i.bibliotecaId from ImagemBiblioteca i where i.bibliotecaId in :ids")
    List<Long> bibliotecasComImagem(@Param("ids") Collection<Long> ids);
    @Modifying
    @Query("delete from ImagemBiblioteca i where i.solicitacaoId = :id")
    void excluirDoPedido(@Param("id") UUID id);
}

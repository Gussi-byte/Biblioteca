package com.library.demo.acervo.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.StatusObra;

import jakarta.persistence.LockModeType;

/**
 * Persistência das obras. Além do CRUD, oferece leitura com lock para
 * serializar operações concorrentes que alteram a disponibilidade.
 */
public interface ObraRepository extends JpaRepository<Obra, Long> {

    /** Opções do formulário: somente disponíveis, com autores na mesma consulta. */
    @EntityGraph(attributePaths = "autores")
    List<Obra> findDistinctByBibliotecaIdAndStatus(Long bibliotecaId, StatusObra status);

    /** A capa herda a visibilidade de todas as bibliotecas que a referenciam. */
    @Query("select distinct o.biblioteca from Obra o where o.nomeArquivoCapa = :nome")
    List<com.library.demo.biblioteca.dominio.Biblioteca> bibliotecasDaCapa(@Param("nome") String nome);

    Optional<Obra> findByIdAndBibliotecaId(Long id, Long bibliotecaId);

    /** Serializa operações que alteram a disponibilidade da mesma obra. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select o from Obra o
            where o.id = :id and o.biblioteca.id = :bibliotecaId
            """)
    Optional<Obra> findByIdAndBibliotecaIdForUpdate(
            @Param("id") Long id,
            @Param("bibliotecaId") Long bibliotecaId);
}

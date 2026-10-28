package com.library.demo.reserva.persistencia;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.acervo.compatibilidade.Obra;

import jakarta.persistence.LockModeType;

/**
 * Repositório de apoio exclusivo ao fluxo de reserva.
 *
 * O lock pessimista evita que duas requisições concorrentes reservem
 * a mesma obra antes que a alteração de status seja persistida.
 */
public interface ReservaObraRepository extends JpaRepository<Obra, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select o from Obra o
            where o.id = :id and o.biblioteca.id = :bibliotecaId
            """)
    Optional<Obra> findByIdAndBibliotecaIdForUpdate(
            @Param("id") Long id,
            @Param("bibliotecaId") Long bibliotecaId);
}

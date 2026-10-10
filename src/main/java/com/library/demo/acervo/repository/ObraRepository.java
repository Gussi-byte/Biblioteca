package com.library.demo.acervo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.library.demo.acervo.model.Obra;

import jakarta.persistence.LockModeType;

/**
 * Persistência das obras. Além do CRUD, oferece leitura com lock para
 * serializar operações concorrentes que alteram a disponibilidade.
 */
public interface ObraRepository extends JpaRepository<Obra, Long> {

    /** Serializa operações que alteram a disponibilidade da mesma obra. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Obra o where o.id = :id")
    Optional<Obra> findByIdForUpdate(@Param("id") Long id);
}

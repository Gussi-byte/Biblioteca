package com.library.demo.integracao.persistencia;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.integracao.dominio.CodigoIntegracaoExterna;
import com.library.demo.integracao.dominio.IntegracaoExterna;

/** Acesso ao cadastro e ao estado habilitado dos provedores externos. */
public interface IntegracaoExternaRepository
        extends JpaRepository<IntegracaoExterna, Long> {

    Optional<IntegracaoExterna> findByCodigo(CodigoIntegracaoExterna codigo);
}

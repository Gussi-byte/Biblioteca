package com.library.demo.catalogo.persistencia;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.library.demo.catalogo.dominio.ReferenciaCatalogoExterno;
import com.library.demo.catalogo.dominio.TipoRecursoCatalogoExterno;
import com.library.demo.integracao.dominio.CodigoIntegracaoExterna;

/** Localiza itens de catálogo pela identidade recebida de um provedor externo. */
public interface ReferenciaCatalogoExternoRepository
        extends JpaRepository<ReferenciaCatalogoExterno, Long> {

    Optional<ReferenciaCatalogoExterno>
            findByIntegracaoExternaCodigoAndTipoRecursoAndIdentificadorExterno(
                    CodigoIntegracaoExterna codigo,
                    TipoRecursoCatalogoExterno tipoRecurso,
                    String identificadorExterno);
}

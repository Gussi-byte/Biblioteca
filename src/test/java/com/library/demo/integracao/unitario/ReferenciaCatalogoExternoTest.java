package com.library.demo.integracao.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.catalogo.dominio.ReferenciaCatalogoExterno;
import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.catalogo.dominio.TipoRecursoCatalogoExterno;
import com.library.demo.integracao.dominio.CodigoIntegracaoExterna;
import com.library.demo.integracao.dominio.IntegracaoExterna;
import com.library.demo.integracao.dominio.TipoIntegracaoExterna;

/** Confere referências externas de obras e edições e recusa provedores incompatíveis. */
class ReferenciaCatalogoExternoTest {

        @Test
        void deveDistinguirReferenciaDeObraEDaEdicao() {
                IntegracaoExterna provedor = integracaoCatalogo();
                ObraBibliografica obra = obra();
                Edicao edicao = Edicao.nova(
                                obra,
                                1899,
                                "Editora",
                                "978-00-00000-00-1",
                                "2ª",
                                null,
                                "Português",
                                256);

                ReferenciaCatalogoExterno referenciaObra = ReferenciaCatalogoExterno.paraObra(
                                provedor,
                                " OL123W ",
                                "42",
                                obra);
                ReferenciaCatalogoExterno referenciaEdicao = ReferenciaCatalogoExterno.paraEdicao(
                                provedor,
                                "OL456M",
                                null,
                                edicao);

                assertEquals(TipoRecursoCatalogoExterno.OBRA,
                                referenciaObra.getTipoRecurso());
                assertEquals("OL123W", referenciaObra.getIdentificadorExterno());
                assertEquals(obra, referenciaObra.getObraBibliografica());
                assertNull(referenciaObra.getEdicao());

                assertEquals(TipoRecursoCatalogoExterno.EDICAO,
                                referenciaEdicao.getTipoRecurso());
                assertEquals(edicao, referenciaEdicao.getEdicao());
                assertNull(referenciaEdicao.getObraBibliografica());
        }

        @Test
        void deveRecusarProvedorQueNaoSejaDeCatalogo() {
                IntegracaoExterna oauth = new IntegracaoExterna(
                                CodigoIntegracaoExterna.GOOGLE_OAUTH,
                                TipoIntegracaoExterna.AUTENTICACAO,
                                "Google OAuth");

                assertThrows(
                                IllegalArgumentException.class,
                                () -> ReferenciaCatalogoExterno.paraObra(
                                                oauth,
                                                "OL123W",
                                                null,
                                                obra()));
        }

        private IntegracaoExterna integracaoCatalogo() {
                return new IntegracaoExterna(
                                CodigoIntegracaoExterna.OPEN_LIBRARY,
                                TipoIntegracaoExterna.CATALOGO,
                                "Open Library");
        }

        private ObraBibliografica obra() {
                return ObraBibliografica.nova(
                                "Dom Casmurro",
                                null,
                                null,
                                TipoObra.LIVRO,
                                List.of(),
                                List.of());
        }
}

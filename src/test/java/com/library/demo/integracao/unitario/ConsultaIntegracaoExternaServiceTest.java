package com.library.demo.integracao.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;
import com.library.demo.integracao.aplicacao.ConsultaIntegracaoExternaService;
import com.library.demo.integracao.dominio.CodigoIntegracaoExterna;
import com.library.demo.integracao.dominio.IntegracaoExterna;
import com.library.demo.integracao.dominio.TipoIntegracaoExterna;
import com.library.demo.integracao.persistencia.IntegracaoExternaRepository;

/** Confere consultas de integrações externas com persistência simulada. */
@ExtendWith(MockitoExtension.class)
class ConsultaIntegracaoExternaServiceTest {

        @Mock
        private IntegracaoExternaRepository repositorio;

        private ConsultaIntegracaoExternaService servico;

        @BeforeEach
        void preparar() {
                servico = new ConsultaIntegracaoExternaService(repositorio);
        }

        @Test
        void deveEntregarIntegracaoAtiva() {
                IntegracaoExterna openLibrary = new IntegracaoExterna(
                                CodigoIntegracaoExterna.OPEN_LIBRARY,
                                TipoIntegracaoExterna.CATALOGO,
                                "Open Library");
                when(repositorio.findByCodigo(CodigoIntegracaoExterna.OPEN_LIBRARY))
                                .thenReturn(Optional.of(openLibrary));

                assertEquals(
                                openLibrary,
                                servico.exigirAtiva(CodigoIntegracaoExterna.OPEN_LIBRARY));
        }

        @Test
        void deveRecusarIntegracaoAusenteOuDesativada() {
                when(repositorio.findByCodigo(CodigoIntegracaoExterna.OPEN_LIBRARY))
                                .thenReturn(Optional.empty());
                assertThrows(
                                ExcecaoServicoExternoIndisponivel.class,
                                () -> servico.exigirAtiva(CodigoIntegracaoExterna.OPEN_LIBRARY));

                IntegracaoExterna openLibrary = new IntegracaoExterna(
                                CodigoIntegracaoExterna.OPEN_LIBRARY,
                                TipoIntegracaoExterna.CATALOGO,
                                "Open Library");
                openLibrary.desativar();
                when(repositorio.findByCodigo(CodigoIntegracaoExterna.OPEN_LIBRARY))
                                .thenReturn(Optional.of(openLibrary));

                assertThrows(
                                ExcecaoServicoExternoIndisponivel.class,
                                () -> servico.exigirAtiva(CodigoIntegracaoExterna.OPEN_LIBRARY));
        }
}

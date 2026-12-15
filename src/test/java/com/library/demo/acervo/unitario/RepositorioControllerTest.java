package com.library.demo.acervo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import org.springframework.util.LinkedMultiValueMap;

import com.library.demo.acervo.aplicacao.ImportacaoCatalogoExternoService;
import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.acervo.aplicacao.dto.item.DadosObraRequest;
import com.library.demo.acervo.compatibilidade.ObraService;
import com.library.demo.acervo.web.controller.RepositorioController;
import com.library.demo.acervo.aplicacao.ConsultaRepositorioService;

/** Confere se o controlador encaminha a importação ao caso de uso correto. */
@ExtendWith(MockitoExtension.class)
class RepositorioControllerTest {

        @Mock
        ObraService obras;
        @Mock
        ConsultaRepositorioService consulta;
        @Mock
        ImportacaoCatalogoExternoService importacao;

        @Test
        void deveEncaminharSelecaoExternaAoCasoDeUsoDeImportacao() {
                var obra = new DadosObraRequest("Dom Casmurro", null, null, null, null, null, null, null, null, null, null, null);
                ItemAcervoCriacaoRequest item = ItemAcervoCriacaoRequest.compatibilidadeLegada();
                RedirectAttributesModelMap redirecionamento = new RedirectAttributesModelMap();

                String destino = controller().salvarObra(
                                obra,
                                item,
                                "Machado de Assis",
                                "Romance",
                                "OL123W",
                                "OL456M",
                                null,
                                new LinkedMultiValueMap<>(),
                                redirecionamento);

                assertEquals("redirect:/repositorio", destino);
                verify(importacao).importarOpenLibrary(
                                eq("OL123W"),
                                eq("OL456M"),
                                argThat(dados -> "Dom Casmurro".equals(dados.getTitulo()) && dados.getId() == null),
                                eq("Machado de Assis"),
                                eq("Romance"),
                                isNull(),
                                eq(item));
                verify(obras, never()).salvarComRelacionamentos(
                                any(),
                                any(),
                                any(),
                                isNull(),
                                any(ItemAcervoCriacaoRequest.class));
        }

        private RepositorioController controller() {
                return new RepositorioController(obras, consulta, importacao);
        }
}

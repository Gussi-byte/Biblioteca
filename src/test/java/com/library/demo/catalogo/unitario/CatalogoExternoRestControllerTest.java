package com.library.demo.catalogo.unitario;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.library.demo.catalogo.aplicacao.CatalogoExternoGateway;
import com.library.demo.catalogo.aplicacao.ConsultaCatalogoExternoService;
import com.library.demo.catalogo.aplicacao.dto.PaginaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaDetalheResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaResumoResponse;
import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.catalogo.web.controller.CatalogoExternoRestController;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;
import com.library.demo.compartilhado.web.ManipuladorExcecoesApi;
import com.library.demo.integracao.aplicacao.ConsultaIntegracaoExternaService;

/** Confere respostas do controlador externo com serviços simulados, sem acessar o provedor. */
class CatalogoExternoRestControllerTest {

        private CatalogoExternoGateway gateway;
        private MockMvc mvc;

        @BeforeEach
        void preparar() {
                gateway = Mockito.mock(CatalogoExternoGateway.class);
                var integracoesExternas = Mockito.mock(ConsultaIntegracaoExternaService.class);
                var servico = new ConsultaCatalogoExternoService(
                                gateway,
                                integracoesExternas);
                mvc = MockMvcBuilders
                                .standaloneSetup(new CatalogoExternoRestController(servico))
                                .setControllerAdvice(new ManipuladorExcecoesApi())
                                .build();
        }

        @Test
        void deveEntregarSomenteAProjecaoControlada() throws Exception {
                var obra = new ObraExternaResumoResponse(
                                "OL123W",
                                "Dom Casmurro",
                                null,
                                List.of("Machado de Assis"),
                                TipoObra.LIVRO,
                                1899,
                                42,
                                List.of("Romance"),
                                "1",
                                "https://covers.openlibrary.org/b/id/1-M.jpg?default=false",
                                "https://openlibrary.org/works/OL123W");
                when(gateway.pesquisarObras("Dom Casmurro", 0, 8))
                                .thenReturn(new PaginaResponse<>(List.of(obra), 0, 8, 1, 1));

                mvc.perform(get("/api/admin/acervo/catalogo-externo/open-library/obras")
                                .param("termo", "Dom Casmurro"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.itens[0].idExterno").value("OL123W"))
                                .andExpect(jsonPath("$.itens[0].categoriasSugeridas[0]")
                                                .value("Romance"))
                                .andExpect(jsonPath("$.itens[0].assuntos").doesNotExist());
        }

        @Test
        void deveResponderBadRequestSemConsultarOProvedor() throws Exception {
                mvc.perform(get("/api/admin/acervo/catalogo-externo/open-library/obras")
                                .param("termo", " "))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.mensagem").exists());
        }

        @Test
        void devePreservarRotasDeDetalheEEdicoes() throws Exception {
                EdicaoExternaResumoResponse edicao = new EdicaoExternaResumoResponse(
                                "OL456M",
                                "OL123W",
                                "Dom Casmurro",
                                null,
                                "Editora Brasileira",
                                "9780000000001",
                                "2ª edição",
                                null,
                                1998,
                                "Português",
                                "Brochura",
                                256,
                                null,
                                null,
                                "https://openlibrary.org/books/OL456M");
                when(gateway.detalharObra("OL123W"))
                                .thenReturn(new ObraExternaDetalheResponse(
                                                "OL123W",
                                                "Dom Casmurro",
                                                null,
                                                "Romance brasileiro.",
                                                TipoObra.LIVRO,
                                                1899,
                                                List.of("Romance"),
                                                null,
                                                null,
                                                "https://openlibrary.org/works/OL123W"));
                when(gateway.listarEdicoes("OL123W", 0, 8))
                                .thenReturn(new PaginaResponse<>(
                                                List.of(edicao),
                                                0,
                                                8,
                                                1,
                                                1));
                when(gateway.detalharEdicao("OL123W", "OL456M"))
                                .thenReturn(edicao);

                mvc.perform(get(
                                "/api/admin/acervo/catalogo-externo/open-library/obras/OL123W"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.idExterno").value("OL123W"));
                mvc.perform(get(
                                "/api/admin/acervo/catalogo-externo/open-library/obras/OL123W/edicoes"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.itens[0].idExterno").value("OL456M"));
                mvc.perform(get(
                                "/api/admin/acervo/catalogo-externo/open-library/obras/OL123W/edicoes/OL456M"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.obraExternaId").value("OL123W"));
        }

        @Test
        void deveResponderServicoIndisponivelSemExporAExcecaoTecnica() throws Exception {
                when(gateway.pesquisarObras("Dom Casmurro", 0, 8))
                                .thenThrow(new ExcecaoServicoExternoIndisponivel(
                                                "token=segredo-sintetico-do-provedor"));

                mvc.perform(get("/api/admin/acervo/catalogo-externo/open-library/obras")
                                .param("termo", "Dom Casmurro"))
                                .andExpect(status().isServiceUnavailable())
                                .andExpect(jsonPath("$.mensagem")
                                                .value("O catálogo externo está temporariamente indisponível."))
                                .andExpect(jsonPath("$.codigo").value("CATALOGO_INDISPONIVEL"))
                                .andExpect(jsonPath("$.detail")
                                                .value("O catálogo externo está temporariamente indisponível."));
        }
}

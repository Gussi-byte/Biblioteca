package com.library.demo.acervo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import com.library.demo.acervo.dominio.ConsultaCatalogo;
import com.library.demo.acervo.aplicacao.dto.PaginaAcervoResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.library.demo.acervo.web.controller.AcervoRestController;
import com.library.demo.acervo.aplicacao.dto.item.ObraAcervoResponse;
import com.library.demo.acervo.aplicacao.dto.item.DisponibilidadeObraResponse;
import com.library.demo.acervo.aplicacao.ConsultaAcervoService;

/** Confere a consulta de obras pela API com o serviço simulado. */
@ExtendWith(MockitoExtension.class)
class AcervoApiTest {

    @Mock
    private ConsultaAcervoService acervoService;

    @InjectMocks
    private AcervoRestController controller;

    @Test
    void deveRetornarObraIndividualPeloContratoAtual() {
        Long obraId = 7L;

        ObraAcervoResponse obra = new ObraAcervoResponse(
                obraId,
                "Dom Casmurro",
                null,
                "Descrição de teste",
                "DISPONIVEL",
                "LIVRO",
                1899,
                "9780000000000",
                "1ª",
                "1",
                "Português",
                256,
                "dom-casmurro.jpg",
                "821.134.3(81)",
                "Editora Nacional",
                new DisponibilidadeObraResponse(3, 2, true, List.of("Setor A")),
                List.of("Machado de Assis"),
                List.of("Literatura"));

        when(acervoService.buscarPorId(obraId)).thenReturn(obra);

        var resposta = controller.buscarPorId(obraId);

        assertEquals(HttpStatus.OK, resposta.getStatusCode());
        assertSame(obra, resposta.getBody());
        assertEquals(obraId, resposta.getBody().getId());
        assertEquals("Dom Casmurro", resposta.getBody().getTitulo());
        assertEquals(List.of("Machado de Assis"), resposta.getBody().getAutores());
        assertEquals("DISPONIVEL", resposta.getBody().getStatus());
        assertEquals("LIVRO", resposta.getBody().getTipo());
        assertEquals("821.134.3(81)", resposta.getBody().getCodigoCdu());
        assertEquals("Editora Nacional", resposta.getBody().getEditora());
        assertEquals(2, resposta.getBody().getDisponibilidade().exemplaresDisponiveis());

        verify(acervoService).buscarPorId(obraId);
    }

    @Test
    void deveListarObrasDoAcervo() {
        ObraAcervoResponse obra = new ObraAcervoResponse();
        obra.setId(1L);
        obra.setTitulo("Obra de teste");

        var filtro = new ConsultaCatalogo(0, 12, "", "livre", null, null, null, "titulo");
        when(acervoService.listarObras(filtro)).thenReturn(new PaginaAcervoResponse(List.of(obra), 0, 12, 1, 1));

        var resposta = controller.listarObras(0, 12, "", "livre", null, null, new org.springframework.util.LinkedMultiValueMap<>(), "titulo");

        assertEquals(HttpStatus.OK, resposta.getStatusCode());
        assertEquals(1, resposta.getBody().itens().size());
        assertEquals("Obra de teste", resposta.getBody().itens().getFirst().getTitulo());

        verify(acervoService).listarObras(filtro);
    }
}

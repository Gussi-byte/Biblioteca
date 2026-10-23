package com.library.demo.acervo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.acervo.aplicacao.ConsultaAcervoService;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.persistencia.ObraRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/** Valida as consultas públicas do acervo da biblioteca ativa. */
@ExtendWith(MockitoExtension.class)
class ConsultaAcervoServiceTest {

    @Mock ObraRepository obras;
    @Mock RegistroAcervoRepository registros;
    @Mock ServicoBibliotecaAtual bibliotecaAtual;
    @Mock Biblioteca biblioteca;
    @Mock RegistroAcervo registro;
    @Mock Edicao edicao;

    @Test
    void obraAusenteDeveGerarErroDeRecursoNaoEncontrado() {
        when(bibliotecaAtual.obter()).thenReturn(biblioteca);
        when(biblioteca.getId()).thenReturn(1L);
        when(obras.findByIdAndBibliotecaId(99L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ExcecaoRecursoNaoEncontrado.class,
                () -> novoServico().buscarPorId(99L));
    }

    @Test
    void deveExporTipoRealEPreservarCamposOpcionaisAusentes() {
        Obra obra = new Obra();
        obra.setId(7L);
        obra.setTitulo("Revista municipal");
        obra.setTipo(TipoObra.REVISTA);

        when(bibliotecaAtual.obter()).thenReturn(biblioteca);
        when(biblioteca.getId()).thenReturn(1L);
        when(obras.findByIdAndBibliotecaId(7L, 1L))
                .thenReturn(Optional.of(obra));
        when(registros.findByObraLegadaIdAndBibliotecaId(7L, 1L))
                .thenReturn(Optional.of(registro));
        when(registro.getEdicao()).thenReturn(edicao);
        when(edicao.getEditora()).thenReturn("Editora Nacional");

        var resposta = novoServico().buscarPorId(7L);

        assertEquals("REVISTA", resposta.getTipo());
        assertNull(resposta.getEdicao());
        assertNull(resposta.getVolume());
        assertEquals("Editora Nacional", resposta.getEditora());
    }

    private ConsultaAcervoService novoServico() {
        return new ConsultaAcervoService(
                obras,
                registros,
                bibliotecaAtual);
    }
}

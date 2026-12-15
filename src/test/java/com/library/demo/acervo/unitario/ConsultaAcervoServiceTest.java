package com.library.demo.acervo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.acervo.aplicacao.ConsultaAcervoService;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.dominio.StatusExemplar;
import com.library.demo.acervo.persistencia.ExemplarRepository;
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

        @Mock
        ObraRepository obras;
        @Mock
        com.library.demo.acervo.persistencia.ConsultaCatalogoRepository catalogo;
        @Mock
        RegistroAcervoRepository registros;
        @Mock
        ExemplarRepository exemplares;
        @Mock
        ServicoBibliotecaAtual bibliotecaAtual;
        @Mock
        Biblioteca biblioteca;
        @Mock
        RegistroAcervo registro;
        @Mock
        Edicao edicao;
        @Mock
        Exemplar exemplarDisponivel;
        @Mock
        Exemplar exemplarEmprestado;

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
                obra.setStatus(StatusObra.DISPONIVEL);

                when(bibliotecaAtual.obter()).thenReturn(biblioteca);
                when(biblioteca.getId()).thenReturn(1L);
                when(obras.findByIdAndBibliotecaId(7L, 1L))
                                .thenReturn(Optional.of(obra));
                when(registros.findByObraLegadaIdAndBibliotecaId(7L, 1L))
                                .thenReturn(Optional.of(registro));
                when(registro.getEdicao()).thenReturn(edicao);
                when(registro.getId()).thenReturn(10L);
                when(edicao.getEditora()).thenReturn("Editora Nacional");
                when(exemplares.findAllByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(10L, 1L))
                                .thenReturn(List.of(exemplarDisponivel, exemplarEmprestado));
                when(exemplarDisponivel.getStatus()).thenReturn(StatusExemplar.DISPONIVEL);
                when(exemplarDisponivel.getLocalizacao()).thenReturn("Setor A · Estante 2");
                when(exemplarEmprestado.getStatus()).thenReturn(StatusExemplar.EMPRESTADO);
                when(exemplarEmprestado.getLocalizacao()).thenReturn("Setor A · Estante 2");

                var resposta = novoServico().buscarPorId(7L);

                assertEquals("REVISTA", resposta.getTipo());
                assertNull(resposta.getEdicao());
                assertNull(resposta.getVolume());
                assertEquals("Editora Nacional", resposta.getEditora());
                assertEquals(2, resposta.getDisponibilidade().totalExemplares());
                assertEquals(1, resposta.getDisponibilidade().exemplaresDisponiveis());
                assertTrue(resposta.getDisponibilidade().podeReservar());
                assertEquals(List.of("Setor A · Estante 2"), resposta.getDisponibilidade().localizacoes());
        }

        private ConsultaAcervoService novoServico() {
                return new ConsultaAcervoService(
                                obras,
                                registros,
                                exemplares,
                                bibliotecaAtual, catalogo);
        }
}

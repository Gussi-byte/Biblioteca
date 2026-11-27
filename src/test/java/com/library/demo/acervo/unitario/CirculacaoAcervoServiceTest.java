package com.library.demo.acervo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.dominio.StatusExemplar;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.acervo.aplicacao.CirculacaoAcervoService;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;

/** Confere a seleção e o bloqueio de exemplares disponíveis na biblioteca atual. */
@ExtendWith(MockitoExtension.class)
class CirculacaoAcervoServiceTest {

        @Mock
        private RegistroAcervoRepository registros;
        @Mock
        private ExemplarRepository exemplares;

        private CirculacaoAcervoService service;

        @BeforeEach
        void configurar() {
                service = new CirculacaoAcervoService(registros, exemplares);
        }

        @Test
        void deveBloquearRegistroEPrimeiroExemplarDisponivelDaBiblioteca() {
                Obra obra = obra(21L, 7L);
                RegistroAcervo registro = mock(RegistroAcervo.class);
                Exemplar emprestado = mock(Exemplar.class);
                Exemplar disponivel = mock(Exemplar.class);
                when(registro.getId()).thenReturn(31L);
                when(emprestado.getStatus()).thenReturn(StatusExemplar.EMPRESTADO);
                when(disponivel.getStatus()).thenReturn(StatusExemplar.DISPONIVEL);
                when(registros.bloquearPorObraLegadaEBiblioteca(21L, 7L))
                                .thenReturn(Optional.of(registro));
                when(exemplares.bloquearPorRegistroEBiblioteca(31L, 7L))
                                .thenReturn(List.of(emprestado, disponivel));

                var contexto = service.bloquearPorObra(obra);

                assertEquals(registro, contexto.registro());
                assertEquals(disponivel, contexto.exemplar());
        }

        @Test
        void deveRecusarObraSemRegistroNaBiblioteca() {
                Obra obra = obra(21L, 7L);
                when(registros.bloquearPorObraLegadaEBiblioteca(21L, 7L))
                                .thenReturn(Optional.empty());

                IllegalStateException erro = assertThrows(
                                IllegalStateException.class,
                                () -> service.bloquearPorObra(obra));

                assertEquals("A obra não possui registro de acervo compatível.", erro.getMessage());
        }

        @Test
        void deveRecusarRegistroSemExemplarNaBiblioteca() {
                Obra obra = obra(21L, 7L);
                RegistroAcervo registro = mock(RegistroAcervo.class);
                when(registro.getId()).thenReturn(31L);
                when(registros.bloquearPorObraLegadaEBiblioteca(21L, 7L))
                                .thenReturn(Optional.of(registro));
                when(exemplares.bloquearPorRegistroEBiblioteca(31L, 7L))
                                .thenReturn(List.of());

                IllegalStateException erro = assertThrows(
                                IllegalStateException.class,
                                () -> service.bloquearPorObra(obra));

                assertEquals(
                                "O registro de acervo não possui exemplar para circulação.",
                                erro.getMessage());
        }

        @Test
        void deveRecusarRegistroSemExemplarDisponivel() {
                Obra obra = obra(21L, 7L);
                RegistroAcervo registro = mock(RegistroAcervo.class);
                Exemplar reservado = mock(Exemplar.class);
                when(registro.getId()).thenReturn(31L);
                when(reservado.getStatus()).thenReturn(StatusExemplar.RESERVADO);
                when(registros.bloquearPorObraLegadaEBiblioteca(21L, 7L))
                                .thenReturn(Optional.of(registro));
                when(exemplares.bloquearPorRegistroEBiblioteca(31L, 7L))
                                .thenReturn(List.of(reservado));

                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class,
                                () -> service.bloquearPorObra(obra));

                assertEquals(
                                "Não há exemplar disponível para esta operação. Atualize a página e tente novamente.",
                                erro.getMessage());
        }

        @Test
        void deveBloquearExemplarReservadoParaLiberarReserva() {
                Obra obra = obra(21L, 7L);
                obra.setStatus(StatusObra.RESERVADO);
                RegistroAcervo registro = mock(RegistroAcervo.class);
                Exemplar disponivel = mock(Exemplar.class);
                Exemplar reservado = mock(Exemplar.class);
                when(registro.getId()).thenReturn(31L);
                when(disponivel.getStatus()).thenReturn(StatusExemplar.DISPONIVEL);
                when(reservado.getStatus()).thenReturn(StatusExemplar.RESERVADO);
                when(registros.bloquearPorObraLegadaEBiblioteca(21L, 7L))
                                .thenReturn(Optional.of(registro));
                when(exemplares.bloquearPorRegistroEBiblioteca(31L, 7L))
                                .thenReturn(List.of(disponivel, reservado));

                var contexto = service.bloquearPorObra(obra);

                assertEquals(reservado, contexto.exemplar());
        }

        @Test
        void deveBloquearExemplarPeloIdEBiblioteca() {
                Exemplar referencia = mock(Exemplar.class);
                Exemplar bloqueado = mock(Exemplar.class);
                when(referencia.getId()).thenReturn(41L);
                when(exemplares.bloquearPorIdEBiblioteca(41L, 7L))
                                .thenReturn(Optional.of(bloqueado));

                assertEquals(bloqueado, service.bloquearExemplar(referencia, 7L));
                verify(exemplares).bloquearPorIdEBiblioteca(41L, 7L);
        }

        private Obra obra(Long obraId, Long bibliotecaId) {
                Biblioteca biblioteca = mock(Biblioteca.class);
                when(biblioteca.getId()).thenReturn(bibliotecaId);
                Obra obra = new Obra();
                obra.setId(obraId);
                obra.associarBiblioteca(biblioteca);
                return obra;
        }
}

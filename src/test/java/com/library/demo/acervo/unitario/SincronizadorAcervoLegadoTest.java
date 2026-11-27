package com.library.demo.acervo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.acervo.dominio.CondicaoExemplar;
import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.dominio.StatusExemplar;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.catalogo.persistencia.EdicaoRepository;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.catalogo.persistencia.ObraBibliograficaRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;

/** Garante a ponte temporária entre a entidade legada e o novo acervo. */
@ExtendWith(MockitoExtension.class)
class SincronizadorAcervoLegadoTest {

        @Mock
        ObraBibliograficaRepository obrasBibliograficas;
        @Mock
        EdicaoRepository edicoes;
        @Mock
        RegistroAcervoRepository registros;
        @Mock
        ExemplarRepository exemplares;
        @Mock
        Biblioteca biblioteca;

        @Test
        void deveCriarCatalogoRegistroEExemplarComOsDadosAtuais() {
                Obra obra = obra(11L);
                obra.setIsbn("978-85-00000-00-1");
                obra.setEdicao("2ª");
                obra.setCodigoCdu("82-3");
                obra.setStatus(StatusObra.REVISAO);
                when(obrasBibliograficas.save(any(ObraBibliografica.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));
                when(edicoes.save(any(Edicao.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));
                when(registros.save(any(RegistroAcervo.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));

                service().criarPara(obra);

                ArgumentCaptor<ObraBibliografica> bibliografica = ArgumentCaptor.forClass(ObraBibliografica.class);
                ArgumentCaptor<Edicao> edicao = ArgumentCaptor.forClass(Edicao.class);
                ArgumentCaptor<RegistroAcervo> registro = ArgumentCaptor.forClass(RegistroAcervo.class);
                ArgumentCaptor<Exemplar> exemplar = ArgumentCaptor.forClass(Exemplar.class);
                verify(obrasBibliograficas).save(bibliografica.capture());
                verify(edicoes).save(edicao.capture());
                verify(registros).save(registro.capture());
                verify(exemplares).save(exemplar.capture());

                assertEquals("Obra de teste", bibliografica.getValue().getTitulo());
                assertSame(bibliografica.getValue(), edicao.getValue().getObraBibliografica());
                assertEquals("9788500000001", edicao.getValue().getIsbnNormalizado());
                assertEquals("2ª", edicao.getValue().getEdicao());
                assertSame(biblioteca, registro.getValue().getBiblioteca());
                assertEquals("82-3", registro.getValue().getCodigoCdu());
                assertEquals("LEGADO-11", exemplar.getValue().getCodigoTombo());
                assertEquals(StatusExemplar.REVISAO, exemplar.getValue().getStatus());
                assertEquals(CondicaoExemplar.BOM, exemplar.getValue().getCondicao());
        }

        @Test
        void deveReutilizarObraEEdicaoAoAdicionarExemplarAoAcervo() {
                Obra obra = obra(12L);
                ObraBibliografica bibliografica = spy(bibliografica(obra));
                doReturn(101L).when(bibliografica).getId();
                Edicao edicao = spy(edicao(bibliografica, obra));
                doReturn(202L).when(edicao).getId();
                when(obrasBibliograficas.findById(101L)).thenReturn(Optional.of(bibliografica));
                when(edicoes.findById(202L)).thenReturn(Optional.of(edicao));
                when(registros.save(any(RegistroAcervo.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));

                service().criarPara(obra, new ItemAcervoCriacaoRequest(
                                101L,
                                202L,
                                null,
                                " TOMBO-2026-1 ",
                                CondicaoExemplar.REGULAR,
                                "Estante B",
                                "Capa marcada"));

                ArgumentCaptor<RegistroAcervo> registro = ArgumentCaptor.forClass(RegistroAcervo.class);
                ArgumentCaptor<Exemplar> exemplar = ArgumentCaptor.forClass(Exemplar.class);
                verify(obrasBibliograficas, never()).save(any(ObraBibliografica.class));
                verify(edicoes, never()).save(any(Edicao.class));
                verify(registros).save(registro.capture());
                verify(exemplares).save(exemplar.capture());
                assertSame(edicao, registro.getValue().getEdicao());
                assertEquals("TOMBO-2026-1", exemplar.getValue().getCodigoTombo());
                assertEquals(CondicaoExemplar.REGULAR, exemplar.getValue().getCondicao());
                assertEquals("Estante B", exemplar.getValue().getLocalizacao());
        }

        @Test
        void deveRecusarEdicaoQueNaoPertenceAObraSelecionada() {
                Obra obra = new Obra();
                obra.setId(13L);
                obra.setTitulo("Obra de teste");
                obra.associarBiblioteca(biblioteca);
                ObraBibliografica selecionada = spy(bibliografica(obra));
                ObraBibliografica outra = spy(bibliografica(obra));
                doReturn(101L).when(selecionada).getId();
                doReturn(999L).when(outra).getId();
                Edicao edicao = edicao(outra, obra);
                when(obrasBibliograficas.findById(101L)).thenReturn(Optional.of(selecionada));
                when(edicoes.findById(202L)).thenReturn(Optional.of(edicao));

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class,
                                () -> service().criarPara(obra, new ItemAcervoCriacaoRequest(
                                                101L, 202L, null, "TOMBO-1", null, null, null)));

                assertEquals(
                                "A edição selecionada não pertence à obra bibliográfica.",
                                erro.getMessage());
                verify(registros, never()).save(any(RegistroAcervo.class));
                verify(exemplares, never()).save(any(Exemplar.class));
        }

        @Test
        void deveRecusarTomboDuplicadoAoCriarItemNoAcervo() {
                Obra obra = obra(14L);
                when(obrasBibliograficas.save(any(ObraBibliografica.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));
                when(edicoes.save(any(Edicao.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));
                when(registros.save(any(RegistroAcervo.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));
                when(exemplares.existsByBibliotecaIdAndCodigoTomboIgnoreCase(
                                7L,
                                "TOMBO-DUPLICADO"))
                                .thenReturn(true);

                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class,
                                () -> service().criarPara(obra, new ItemAcervoCriacaoRequest(
                                                null,
                                                null,
                                                null,
                                                " TOMBO-DUPLICADO ",
                                                CondicaoExemplar.BOM,
                                                null,
                                                null)));

                assertEquals(
                                "Já existe um exemplar com este código de tombo na biblioteca ativa.",
                                erro.getMessage());
                verify(exemplares, never()).save(any(Exemplar.class));
        }

        @Test
        void deveSincronizarCatalogoEExemplarDaMesmaBiblioteca() {
                Obra obra = obra(21L);
                obra.setAnoPublicacao(2000);
                ObraBibliografica bibliografica = bibliografica(obra);
                Edicao edicao = edicao(bibliografica, obra);
                RegistroAcervo registro = spy(RegistroAcervo.vincular(obra, edicao));
                doReturn(31L).when(registro).getId();
                Exemplar exemplar = Exemplar.inicialDe(
                                registro,
                                "TOMBO-1",
                                StatusObra.DISPONIVEL);
                obra.setAnoPublicacao(2026);
                obra.setStatus(StatusObra.EMPRESTADO);

                when(registros.findByObraLegadaIdAndBibliotecaId(21L, 7L))
                                .thenReturn(Optional.of(registro));
                when(exemplares.findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(31L, 7L))
                                .thenReturn(Optional.of(exemplar));

                service().sincronizarCom(obra);

                assertEquals(2026, edicao.getAnoPublicacao());
                assertEquals(StatusExemplar.EMPRESTADO, exemplar.getStatus());
                verify(obrasBibliograficas).save(bibliografica);
                verify(edicoes).save(edicao);
                verify(registros).save(registro);
                verify(exemplares).save(exemplar);
        }

        @Test
        void deveAtualizarStatusSemRegravarMetadadosCompartilhados() {
                Obra obra = obra(41L);
                obra.setAnoPublicacao(2000);
                ObraBibliografica bibliografica = bibliografica(obra);
                Edicao edicao = edicao(bibliografica, obra);
                RegistroAcervo registro = spy(RegistroAcervo.vincular(obra, edicao));
                doReturn(51L).when(registro).getId();
                Exemplar exemplar = Exemplar.inicialDe(
                                registro,
                                "TOMBO-2",
                                StatusObra.DISPONIVEL);
                obra.setAnoPublicacao(2026);
                obra.setStatus(StatusObra.RESERVADO);

                when(registros.findByObraLegadaIdAndBibliotecaId(41L, 7L))
                                .thenReturn(Optional.of(registro));
                when(exemplares.findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(51L, 7L))
                                .thenReturn(Optional.of(exemplar));

                service().sincronizarStatusCom(obra);

                assertEquals(2000, edicao.getAnoPublicacao());
                assertEquals(StatusExemplar.RESERVADO, exemplar.getStatus());
                verify(obrasBibliograficas, never()).save(any(ObraBibliografica.class));
                verify(edicoes, never()).save(any(Edicao.class));
                verify(registros, never()).save(any(RegistroAcervo.class));
                verify(exemplares).save(exemplar);
        }

        @Test
        void deveAtualizarOsDadosFisicosDoExemplarInicial() {
                Obra obra = obra(61L);
                ObraBibliografica bibliografica = bibliografica(obra);
                Edicao edicao = edicao(bibliografica, obra);
                RegistroAcervo registro = spy(RegistroAcervo.vincular(obra, edicao));
                doReturn(71L).when(registro).getId();
                Exemplar exemplar = spy(Exemplar.inicialDe(
                                registro,
                                "TOMBO-ANTIGO",
                                StatusObra.DISPONIVEL));
                doReturn(81L).when(exemplar).getId();
                when(registros.findByObraLegadaIdAndBibliotecaId(61L, 7L))
                                .thenReturn(Optional.of(registro));
                when(exemplares.findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(71L, 7L))
                                .thenReturn(Optional.of(exemplar));

                service().atualizarExemplarInicial(obra, new ItemAcervoCriacaoRequest(
                                null,
                                null,
                                null,
                                " TOMBO-NOVO ",
                                CondicaoExemplar.DANIFICADO,
                                "Sala técnica",
                                "Aguardando reparo"));

                assertEquals("TOMBO-NOVO", exemplar.getCodigoTombo());
                assertEquals(CondicaoExemplar.DANIFICADO, exemplar.getCondicao());
                assertEquals("Sala técnica", exemplar.getLocalizacao());
                assertEquals("Aguardando reparo", exemplar.getObservacoes());
                verify(exemplares).save(exemplar);
        }

        @Test
        void devePreservarExemplarQuandoNovoTomboJaExiste() {
                Obra obra = obra(62L);
                ObraBibliografica bibliografica = bibliografica(obra);
                Edicao edicao = edicao(bibliografica, obra);
                RegistroAcervo registro = spy(RegistroAcervo.vincular(obra, edicao));
                doReturn(72L).when(registro).getId();
                Exemplar exemplar = spy(Exemplar.inicialDe(
                                registro,
                                "TOMBO-ORIGINAL",
                                StatusObra.DISPONIVEL));
                doReturn(82L).when(exemplar).getId();
                when(registros.findByObraLegadaIdAndBibliotecaId(62L, 7L))
                                .thenReturn(Optional.of(registro));
                when(exemplares.findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(72L, 7L))
                                .thenReturn(Optional.of(exemplar));
                when(exemplares.existsByBibliotecaIdAndCodigoTomboIgnoreCaseAndIdNot(
                                7L,
                                "TOMBO-DUPLICADO",
                                82L))
                                .thenReturn(true);

                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class,
                                () -> service().atualizarExemplarInicial(
                                                obra,
                                                new ItemAcervoCriacaoRequest(
                                                                null,
                                                                null,
                                                                null,
                                                                "TOMBO-DUPLICADO",
                                                                CondicaoExemplar.DANIFICADO,
                                                                "Sala técnica",
                                                                "Não deve ser aplicado")));

                assertEquals(
                                "Já existe um exemplar com este código de tombo na biblioteca ativa.",
                                erro.getMessage());
                assertEquals("TOMBO-ORIGINAL", exemplar.getCodigoTombo());
                assertEquals(CondicaoExemplar.BOM, exemplar.getCondicao());
                verify(exemplares, never()).save(any(Exemplar.class));
        }

        private ObraBibliografica bibliografica(Obra obra) {
                return ObraBibliografica.nova(
                                obra.getTitulo(),
                                obra.getSubtitulo(),
                                obra.getDescricao(),
                                obra.getTipo(),
                                obra.getAutores(),
                                obra.getCategorias());
        }

        private Edicao edicao(ObraBibliografica bibliografica, Obra obra) {
                return Edicao.nova(
                                bibliografica,
                                obra.getAnoPublicacao(),
                                null,
                                obra.getIsbn(),
                                obra.getEdicao(),
                                obra.getVolume(),
                                obra.getIdioma(),
                                obra.getQuantidadePaginas());
        }

        private SincronizadorAcervoLegado service() {
                return new SincronizadorAcervoLegado(
                                obrasBibliograficas,
                                edicoes,
                                registros,
                                exemplares);
        }

        private Obra obra(Long id) {
                when(biblioteca.getId()).thenReturn(7L);
                Obra obra = new Obra();
                obra.setId(id);
                obra.setTitulo("Obra de teste");
                obra.associarBiblioteca(biblioteca);
                return obra;
        }
}

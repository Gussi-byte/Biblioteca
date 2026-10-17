package com.library.demo.acervo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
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

import com.library.demo.acervo.model.CondicaoExemplar;
import com.library.demo.acervo.model.Edicao;
import com.library.demo.acervo.model.Exemplar;
import com.library.demo.acervo.model.Obra;
import com.library.demo.acervo.model.ObraBibliografica;
import com.library.demo.acervo.model.RegistroAcervo;
import com.library.demo.acervo.model.StatusExemplar;
import com.library.demo.acervo.model.StatusObra;
import com.library.demo.acervo.repository.EdicaoRepository;
import com.library.demo.acervo.repository.ExemplarRepository;
import com.library.demo.acervo.repository.ObraBibliograficaRepository;
import com.library.demo.acervo.repository.RegistroAcervoRepository;
import com.library.demo.acervo.service.EstruturaAcervoService;
import com.library.demo.biblioteca.model.Biblioteca;

@ExtendWith(MockitoExtension.class)
class EstruturaAcervoServiceTest {

    @Mock ObraBibliograficaRepository obrasBibliograficas;
    @Mock EdicaoRepository edicoes;
    @Mock RegistroAcervoRepository registros;
    @Mock ExemplarRepository exemplares;
    @Mock Biblioteca biblioteca;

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

        ArgumentCaptor<ObraBibliografica> bibliografica =
                ArgumentCaptor.forClass(ObraBibliografica.class);
        ArgumentCaptor<Edicao> edicao = ArgumentCaptor.forClass(Edicao.class);
        ArgumentCaptor<RegistroAcervo> registro =
                ArgumentCaptor.forClass(RegistroAcervo.class);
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
    void deveSincronizarCatalogoEExemplarDaMesmaBiblioteca() {
        Obra obra = obra(21L);
        obra.setAnoPublicacao(2000);
        ObraBibliografica bibliografica = ObraBibliografica.aPartirDe(obra);
        Edicao edicao = Edicao.aPartirDe(bibliografica, obra);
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
        ObraBibliografica bibliografica = ObraBibliografica.aPartirDe(obra);
        Edicao edicao = Edicao.aPartirDe(bibliografica, obra);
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

    private EstruturaAcervoService service() {
        return new EstruturaAcervoService(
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

package com.library.demo.acervo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.acervo.dto.NovaEdicaoAcervoDTO;
import com.library.demo.acervo.dto.AlterarSituacaoRegistroDTO;
import com.library.demo.acervo.dto.NovoExemplarDTO;
import com.library.demo.acervo.dto.NovoRegistroAcervoDTO;
import com.library.demo.acervo.model.CondicaoExemplar;
import com.library.demo.acervo.model.Edicao;
import com.library.demo.acervo.model.Exemplar;
import com.library.demo.acervo.model.Obra;
import com.library.demo.acervo.model.ObraBibliografica;
import com.library.demo.acervo.model.RegistroAcervo;
import com.library.demo.acervo.model.StatusExemplar;
import com.library.demo.acervo.model.SituacaoRegistroAcervo;
import com.library.demo.acervo.repository.EdicaoRepository;
import com.library.demo.acervo.repository.ExemplarRepository;
import com.library.demo.acervo.repository.ObraBibliograficaRepository;
import com.library.demo.acervo.repository.RegistroAcervoRepository;
import com.library.demo.acervo.service.AcervoAdministrativoService;
import com.library.demo.biblioteca.model.Biblioteca;
import com.library.demo.biblioteca.servico.ServicoBibliotecaAtual;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

@ExtendWith(MockitoExtension.class)
class AcervoAdministrativoServiceTest {

    @Mock ObraBibliograficaRepository obrasBibliograficas;
    @Mock EdicaoRepository edicoes;
    @Mock RegistroAcervoRepository registros;
    @Mock ExemplarRepository exemplares;
    @Mock ServicoBibliotecaAtual bibliotecaAtual;
    @Mock Biblioteca biblioteca;

    private AcervoAdministrativoService service;

    @BeforeEach
    void configurar() {
        when(bibliotecaAtual.obter()).thenReturn(biblioteca);
        when(biblioteca.getId()).thenReturn(7L);
        service = new AcervoAdministrativoService(
                obrasBibliograficas,
                edicoes,
                registros,
                exemplares,
                bibliotecaAtual);
    }

    @Test
    void deveCriarEdicaoCompartilhadaERegistroNaBibliotecaAtiva() {
        ObraBibliografica obra = obraBibliografica(11L);
        when(obrasBibliograficas.findById(11L)).thenReturn(Optional.of(obra));
        when(edicoes.save(any(Edicao.class))).thenAnswer(chamada -> {
            Edicao edicao = chamada.getArgument(0);
            ReflectionTestUtils.setField(edicao, "id", 21L);
            return edicao;
        });
        when(registros.save(any(RegistroAcervo.class))).thenAnswer(chamada -> {
            RegistroAcervo registro = chamada.getArgument(0);
            ReflectionTestUtils.setField(registro, "id", 31L);
            return registro;
        });

        var resposta = service.cadastrarEdicao(
                11L,
                new NovaEdicaoAcervoDTO(
                        2026,
                        "Editora Municipal",
                        "978-85-12345-67-8",
                        "2ª",
                        "1",
                        "Português",
                        320,
                        "82-3"));

        assertEquals(11L, resposta.obraBibliograficaId());
        assertEquals(21L, resposta.edicaoId());
        assertEquals(31L, resposta.registroAcervoId());

        ArgumentCaptor<Edicao> edicao = ArgumentCaptor.forClass(Edicao.class);
        ArgumentCaptor<RegistroAcervo> registro =
                ArgumentCaptor.forClass(RegistroAcervo.class);
        verify(edicoes).save(edicao.capture());
        verify(registros).save(registro.capture());
        assertEquals("9788512345678", edicao.getValue().getIsbnNormalizado());
        assertEquals("Editora Municipal", edicao.getValue().getEditora());
        assertEquals(7L, registro.getValue().getBiblioteca().getId());
        assertEquals("82-3", registro.getValue().getCodigoCdu());
        assertEquals(SituacaoRegistroAcervo.RASCUNHO, registro.getValue().getSituacao());
    }

    @Test
    void deveImpedirRegistroDuplicadoNaMesmaBiblioteca() {
        Edicao edicao = edicao(21L);
        when(edicoes.findById(21L)).thenReturn(Optional.of(edicao));
        when(registros.existsByEdicaoIdAndBibliotecaId(21L, 7L)).thenReturn(true);

        assertThrows(
                ExcecaoConflitoNegocio.class,
                () -> service.registrarEdicaoExistente(
                        21L,
                        new NovoRegistroAcervoDTO(null)));

        verify(registros, never()).save(any());
    }

    @Test
    void deveRecusarExemplarParaRegistroDeOutraBiblioteca() {
        when(registros.findByIdAndBibliotecaId(31L, 7L))
                .thenReturn(Optional.empty());

        assertThrows(
                ExcecaoRecursoNaoEncontrado.class,
                () -> service.cadastrarExemplar(
                        31L,
                        new NovoExemplarDTO(
                                "TOMBO-1",
                                CondicaoExemplar.BOM,
                                null,
                                null)));

        verify(exemplares, never()).save(any());
    }

    @Test
    void deveCadastrarExemplarDisponivelSemDuplicarTombo() {
        RegistroAcervo registro = registro(31L);
        when(registros.findByIdAndBibliotecaId(31L, 7L))
                .thenReturn(Optional.of(registro));
        when(exemplares.existsByBibliotecaIdAndCodigoTomboIgnoreCase(7L, "TOMBO-2"))
                .thenReturn(false);
        when(exemplares.save(any(Exemplar.class))).thenAnswer(chamada -> {
            Exemplar exemplar = chamada.getArgument(0);
            ReflectionTestUtils.setField(exemplar, "id", 41L);
            return exemplar;
        });

        var resposta = service.cadastrarExemplar(
                31L,
                new NovoExemplarDTO(
                        " TOMBO-2 ",
                        CondicaoExemplar.REGULAR,
                        "Sala 1",
                        "Capa marcada"));

        assertEquals(41L, resposta.exemplarId());
        assertEquals("TOMBO-2", resposta.codigoTombo());
        assertEquals(StatusExemplar.DISPONIVEL, resposta.status());
        assertEquals(CondicaoExemplar.REGULAR, resposta.condicao());
    }

    @Test
    void deveAdiarMultiplasCopiasAteMigrarOsEmprestimos() {
        RegistroAcervo registro = registro(31L);
        when(registros.findByIdAndBibliotecaId(31L, 7L))
                .thenReturn(Optional.of(registro));
        when(exemplares.countByRegistroAcervoIdAndBibliotecaId(31L, 7L))
                .thenReturn(1L);

        ExcecaoConflitoNegocio erro = assertThrows(
                ExcecaoConflitoNegocio.class,
                () -> service.cadastrarExemplar(
                        31L,
                        new NovoExemplarDTO(
                                "TOMBO-3",
                                CondicaoExemplar.BOM,
                                null,
                                null)));

        assertEquals(
                "Múltiplos exemplares serão liberados após a migração dos empréstimos.",
                erro.getMessage());
        verify(exemplares, never()).save(any());
    }

    @Test
    void deveDetalharSomenteRegistroDaBibliotecaAtiva() {
        RegistroAcervo registro = registro(31L);
        Exemplar exemplar = Exemplar.novo(
                registro,
                "TOMBO-4",
                CondicaoExemplar.BOM,
                "Estante A",
                null);
        ReflectionTestUtils.setField(exemplar, "id", 41L);
        when(registros.findByIdAndBibliotecaId(31L, 7L))
                .thenReturn(Optional.of(registro));
        when(exemplares.findAllByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(31L, 7L))
                .thenReturn(List.of(exemplar));

        var resposta = service.detalharRegistro(31L);

        assertEquals(31L, resposta.registroAcervoId());
        assertEquals(11L, resposta.obraBibliograficaId());
        assertEquals("Obra compartilhada", resposta.titulo());
        assertEquals(1, resposta.exemplares().size());
        assertEquals("TOMBO-4", resposta.exemplares().getFirst().codigoTombo());
        assertEquals(SituacaoRegistroAcervo.RASCUNHO, resposta.situacao());
    }

    @Test
    void deveExigirExemplarAntesDePublicarRegistro() {
        RegistroAcervo registro = registro(31L);
        when(registros.findByIdAndBibliotecaId(31L, 7L))
                .thenReturn(Optional.of(registro));
        when(exemplares.countByRegistroAcervoIdAndBibliotecaId(31L, 7L))
                .thenReturn(0L);

        assertThrows(
                ExcecaoConflitoNegocio.class,
                () -> service.alterarSituacao(
                        31L,
                        new AlterarSituacaoRegistroDTO(SituacaoRegistroAcervo.ATIVO)));

        verify(registros, never()).save(any());
    }

    @Test
    void devePublicarRegistroComExemplar() {
        RegistroAcervo registro = registro(31L);
        when(registros.findByIdAndBibliotecaId(31L, 7L))
                .thenReturn(Optional.of(registro));
        when(exemplares.countByRegistroAcervoIdAndBibliotecaId(31L, 7L))
                .thenReturn(1L);
        when(registros.save(registro)).thenReturn(registro);

        var resposta = service.alterarSituacao(
                31L,
                new AlterarSituacaoRegistroDTO(SituacaoRegistroAcervo.ATIVO));

        assertEquals(SituacaoRegistroAcervo.ATIVO, resposta.situacao());
        assertEquals(SituacaoRegistroAcervo.ATIVO, registro.getSituacao());
    }

    private ObraBibliografica obraBibliografica(Long id) {
        Obra obra = new Obra();
        obra.setTitulo("Obra compartilhada");
        ObraBibliografica bibliografica = ObraBibliografica.aPartirDe(obra);
        ReflectionTestUtils.setField(bibliografica, "id", id);
        return bibliografica;
    }

    private Edicao edicao(Long id) {
        Edicao edicao = Edicao.nova(
                obraBibliografica(11L),
                2026,
                null,
                null,
                null,
                null,
                null,
                null);
        ReflectionTestUtils.setField(edicao, "id", id);
        return edicao;
    }

    private RegistroAcervo registro(Long id) {
        RegistroAcervo registro = RegistroAcervo.registrar(
                biblioteca,
                edicao(21L),
                null);
        ReflectionTestUtils.setField(registro, "id", id);
        return registro;
    }
}

package com.library.demo.biblioteca;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.biblioteca.configuracao.PropriedadesContextoBiblioteca;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.persistencia.BibliotecaRepository;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;

@ExtendWith(MockitoExtension.class)
class ServicoBibliotecaAtualTest {

    @Mock
    private BibliotecaRepository bibliotecas;

    private PropriedadesContextoBiblioteca propriedades;
    private ServicoBibliotecaAtual servico;

    @BeforeEach
    void configurar() {
        propriedades = new PropriedadesContextoBiblioteca();
        servico = new ServicoBibliotecaAtual(bibliotecas, propriedades);
    }

    @Test
    void deveResolverBibliotecaMunicipalAtivaPorPadrao() {
        Biblioteca biblioteca = new Biblioteca(
                Biblioteca.NOME_PADRAO,
                Biblioteca.SLUG_PADRAO);
        when(bibliotecas.findBySlugAndAtivaTrue(Biblioteca.SLUG_PADRAO))
                .thenReturn(Optional.of(biblioteca));

        assertEquals(biblioteca, servico.obter());
        verify(bibliotecas).findBySlugAndAtivaTrue(Biblioteca.SLUG_PADRAO);
    }

    @Test
    void deveRespeitarSlugPadraoConfigurado() {
        propriedades.setSlugPadrao("biblioteca-bairro");
        Biblioteca biblioteca = new Biblioteca(
                "Biblioteca do Bairro",
                "biblioteca-bairro");
        when(bibliotecas.findBySlugAndAtivaTrue("biblioteca-bairro"))
                .thenReturn(Optional.of(biblioteca));

        assertEquals(biblioteca, servico.obter());
    }

    @Test
    void deveFalharQuandoBibliotecaConfiguradaNaoEstiverAtiva() {
        when(bibliotecas.findBySlugAndAtivaTrue(Biblioteca.SLUG_PADRAO))
                .thenReturn(Optional.empty());

        IllegalStateException erro = assertThrows(
                IllegalStateException.class,
                servico::obter);

        assertEquals(
                "A biblioteca ativa configurada não foi encontrada: biblioteca-municipal",
                erro.getMessage());
    }

    @Test
    void deveRecusarSlugPadraoInvalido() {
        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> propriedades.setSlugPadrao("Biblioteca Municipal"));

        assertEquals(
                "O slug padrão da biblioteca deve usar letras minúsculas, números e hífens.",
                erro.getMessage());
    }
}

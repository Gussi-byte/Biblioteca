package com.library.demo.preferencia.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.preferencia.dominio.ConfiguracaoVisual;
import com.library.demo.preferencia.persistencia.ConfiguracaoVisualRepository;
import com.library.demo.preferencia.aplicacao.ConfiguracaoVisualService;
import com.library.demo.usuario.dominio.Usuario;

/** Confere leitura e atualização das configurações visuais com persistência simulada. */
@ExtendWith(MockitoExtension.class)
class ConfiguracaoVisualServiceTest {

    @Mock
    private ConfiguracaoVisualRepository configuracoes;

    @Mock
    private ServicoBibliotecaAtual bibliotecaAtual;

    @Mock
    private Biblioteca biblioteca;

    @InjectMocks
    private ConfiguracaoVisualService service;

    @Test
    void deveUsarTemaVerdeQuandoAindaNaoExisteConfiguracao() {
        configurarBibliotecaAtual();
        when(configuracoes.findByBiblioteca_Id(1L))
                .thenReturn(Optional.empty());

        var resposta = service.obter();

        assertEquals("verde", resposta.tema());
    }

    @Test
    void devePersistirTemaEAdministradorResponsavel() {
        configurarBibliotecaAtual();
        Usuario administrador = new Usuario();
        administrador.setEmail("admin@biblioteca.gov.br");

        when(configuracoes.findByBiblioteca_Id(1L))
                .thenReturn(Optional.empty());
        when(configuracoes.save(any(ConfiguracaoVisual.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        var resposta = service.atualizarTema("AZUL", administrador);

        assertEquals("azul", resposta.tema());
        assertEquals("admin@biblioteca.gov.br", resposta.atualizadoPor());
        assertNotNull(resposta.atualizadoEm());
        verify(configuracoes).save(any(ConfiguracaoVisual.class));
    }

    @Test
    void naoDeveConsultarBancoParaTemaDesconhecido() {
        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> service.atualizarTema("vermelho", new Usuario()));

        assertEquals("O tema informado não é suportado.", erro.getMessage());
        verify(configuracoes, never()).findByBiblioteca_Id(any());
        verify(configuracoes, never()).save(any());
    }

    private void configurarBibliotecaAtual() {
        when(bibliotecaAtual.obter()).thenReturn(biblioteca);
        when(biblioteca.getId()).thenReturn(1L);
    }
}

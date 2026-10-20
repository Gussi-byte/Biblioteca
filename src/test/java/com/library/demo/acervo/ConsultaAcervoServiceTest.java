package com.library.demo.acervo;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.acervo.compatibilidade.persistencia.ObraRepository;
import com.library.demo.acervo.aplicacao.ConsultaAcervoService;
import com.library.demo.biblioteca.model.Biblioteca;
import com.library.demo.biblioteca.servico.ServicoBibliotecaAtual;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/** Valida as consultas públicas do acervo da biblioteca ativa. */
@ExtendWith(MockitoExtension.class)
class ConsultaAcervoServiceTest {

    @Mock ObraRepository obras;
    @Mock ServicoBibliotecaAtual bibliotecaAtual;
    @Mock Biblioteca biblioteca;

    @Test
    void obraAusenteDeveGerarErroDeRecursoNaoEncontrado() {
        when(bibliotecaAtual.obter()).thenReturn(biblioteca);
        when(biblioteca.getId()).thenReturn(1L);
        when(obras.findByIdAndBibliotecaId(99L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ExcecaoRecursoNaoEncontrado.class,
                () -> new ConsultaAcervoService(obras, bibliotecaAtual).buscarPorId(99L));
    }
}

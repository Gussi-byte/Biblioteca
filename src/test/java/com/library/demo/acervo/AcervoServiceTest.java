package com.library.demo.acervo;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.acervo.repository.ObraRepository;
import com.library.demo.acervo.service.AcervoService;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

@ExtendWith(MockitoExtension.class)
class AcervoServiceTest {

    @Mock ObraRepository obras;

    @Test
    void obraAusenteDeveGerarErroDeRecursoNaoEncontrado() {
        when(obras.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ExcecaoRecursoNaoEncontrado.class,
                () -> new AcervoService(obras).buscarPorId(99L));
    }
}

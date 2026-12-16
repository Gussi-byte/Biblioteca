package com.library.demo.biblioteca.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import com.library.demo.biblioteca.aplicacao.CotasCriacaoBiblioteca;
import com.library.demo.biblioteca.aplicacao.LimiteSolicitacaoBiblioteca;
import com.library.demo.biblioteca.configuracao.PropriedadesCriacaoBiblioteca;
import com.library.demo.biblioteca.dominio.ControleCriacaoBiblioteca;
import com.library.demo.biblioteca.persistencia.BibliotecaRepository;
import com.library.demo.biblioteca.persistencia.ControleCriacaoBibliotecaRepository;
import com.library.demo.biblioteca.persistencia.ImagemBibliotecaRepository;
import com.library.demo.biblioteca.persistencia.SolicitacaoCriacaoBibliotecaRepository;

class CotasCriacaoBibliotecaTest {
    private final ControleCriacaoBibliotecaRepository controle = mock(ControleCriacaoBibliotecaRepository.class);
    private final ImagemBibliotecaRepository imagens = mock(ImagemBibliotecaRepository.class);
    private final BibliotecaRepository bibliotecas = mock(BibliotecaRepository.class);
    private final PropriedadesCriacaoBiblioteca regras = new PropriedadesCriacaoBiblioteca();
    private final CotasCriacaoBiblioteca cotas = new CotasCriacaoBiblioteca(controle,
            mock(SolicitacaoCriacaoBibliotecaRepository.class), bibliotecas,
            imagens, regras, Clock.systemUTC());

    @Test void limiteCumulativoIncluiImagemNovaSemConsumirTaxaQuandoNaoCabe() {
        when(imagens.somarBytes()).thenReturn(regras.getBytesImagens() - 100);
        assertThrows(LimiteSolicitacaoBiblioteca.class, () -> cotas.validarEnvio(1L, 101));
        verifyNoInteractions(controle);
        var janela = mock(ControleCriacaoBiblioteca.class);
        when(controle.bloquear()).thenReturn(janela);
        when(janela.reservarEnvio(any(), eq(regras.getEnviosPorHora()))).thenReturn(true);
        assertDoesNotThrow(() -> cotas.validarEnvio(1L, 100));
    }

    @Test void taxaGlobalEsgotadaRecusaNovoPedidoMesmoComEspaco() {
        var janela = mock(ControleCriacaoBiblioteca.class);
        when(controle.bloquear()).thenReturn(janela);
        when(janela.reservarEnvio(any(), eq(regras.getEnviosPorHora()))).thenReturn(false);
        assertThrows(LimiteSolicitacaoBiblioteca.class, () -> cotas.validarEnvio(1L, 0));
    }

    @Test void capacidadeGlobalContinuaProtegidaSemLimiteIndividualDeBibliotecas() {
        when(bibliotecas.count()).thenReturn((long) regras.getMaximoBibliotecas());
        assertThrows(LimiteSolicitacaoBiblioteca.class, cotas::validarAprovacao);
    }
}

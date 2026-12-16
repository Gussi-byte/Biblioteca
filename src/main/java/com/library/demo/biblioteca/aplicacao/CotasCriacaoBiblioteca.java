package com.library.demo.biblioteca.aplicacao;

import java.time.Clock;
import java.time.Duration;
import com.library.demo.biblioteca.configuracao.PropriedadesCriacaoBiblioteca;
import com.library.demo.biblioteca.dominio.EstadoSolicitacaoBiblioteca;
import com.library.demo.biblioteca.persistencia.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Cotas revalidadas sob a mesma linha de controle em todas as instâncias. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class CotasCriacaoBiblioteca {
    private final ControleCriacaoBibliotecaRepository controle;
    private final SolicitacaoCriacaoBibliotecaRepository pedidos;
    private final BibliotecaRepository bibliotecas;
    private final ImagemBibliotecaRepository imagens;
    private final PropriedadesCriacaoBiblioteca regras;
    private final Clock relogio;
    public CotasCriacaoBiblioteca(ControleCriacaoBibliotecaRepository controle,
            SolicitacaoCriacaoBibliotecaRepository pedidos, BibliotecaRepository bibliotecas,
            ImagemBibliotecaRepository imagens, PropriedadesCriacaoBiblioteca regras, Clock relogio) {
        this.controle = controle; this.pedidos = pedidos; this.bibliotecas = bibliotecas;
        this.imagens = imagens; this.regras = regras; this.relogio = relogio;
    }
    public void bloquear() { controle.bloquear(); }
    public void exigirHabilitada() {
        if (!regras.isHabilitada()) throw new CanalCriacaoBibliotecaIndisponivel();
    }
    public void validarEnvio(Long conta, int bytes) {
        exigirHabilitada();
        if (pedidos.existsBySolicitanteIdAndEstado(conta, EstadoSolicitacaoBiblioteca.PENDENTE))
            throw new LimiteSolicitacaoBiblioteca("Sua conta já possui um pedido pendente. Acompanhe a análise.");
        validarAprovacao();
        if (pedidos.countByEstado(EstadoSolicitacaoBiblioteca.PENDENTE) >= regras.getMaximoPendentes()
                || pedidos.count() >= regras.getMaximoPedidosRetidos())
            throw new LimiteSolicitacaoBiblioteca("A fila de pedidos está temporariamente cheia. Tente mais tarde.");
        if (pedidos.countBySolicitanteIdAndCriadoEmAfter(conta, relogio.instant().minus(Duration.ofHours(1)))
                >= regras.getEnviosPorContaHora())
            throw new LimiteSolicitacaoBiblioteca("O limite de pedidos por hora foi atingido. Tente mais tarde.");
        if (bytes > 0 && imagens.somarBytes() > regras.getBytesImagens() - bytes)
            throw new LimiteSolicitacaoBiblioteca("Não há espaço disponível para outra imagem. Tente sem imagem ou mais tarde.");
        if (!controle.bloquear().reservarEnvio(relogio.instant(), regras.getEnviosPorHora()))
            throw new LimiteSolicitacaoBiblioteca("O limite de envios do portal foi atingido. Tente mais tarde.");
    }
    public void validarAprovacao() {
        if (bibliotecas.count() >= regras.getMaximoBibliotecas())
            throw new LimiteSolicitacaoBiblioteca("A capacidade de bibliotecas do portal foi atingida.");
    }
}

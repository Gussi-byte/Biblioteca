package com.library.demo.biblioteca.aplicacao;

import java.time.Clock;
import java.time.Duration;
import com.library.demo.biblioteca.configuracao.PropriedadesCriacaoBiblioteca;
import com.library.demo.biblioteca.dominio.EstadoSolicitacaoBiblioteca;
import com.library.demo.biblioteca.persistencia.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lotes limitados; recusa/expiração removem a imagem, aprovação preserva a única cópia institucional. */
@Service
public class RetencaoSolicitacoesBiblioteca {
    private final CotasCriacaoBiblioteca cotas;
    private final SolicitacaoCriacaoBibliotecaRepository pedidos;
    private final ImagemBibliotecaRepository imagens;
    private final PropriedadesCriacaoBiblioteca regras;
    private final Clock relogio;
    public RetencaoSolicitacoesBiblioteca(CotasCriacaoBiblioteca cotas, SolicitacaoCriacaoBibliotecaRepository pedidos,
            ImagemBibliotecaRepository imagens, PropriedadesCriacaoBiblioteca regras, Clock relogio) {
        this.cotas = cotas; this.pedidos = pedidos; this.imagens = imagens; this.regras = regras; this.relogio = relogio;
    }
    @Transactional
    public void executar() {
        cotas.bloquear();
        var agora = relogio.instant();
        var lote = PageRequest.of(0, 50);
        for (var id : pedidos.vencidos(EstadoSolicitacaoBiblioteca.PENDENTE,
                agora.minus(Duration.ofDays(regras.getDiasPendente())), lote)) {
            var pedido = pedidos.bloquear(id).orElseThrow();
            if (pedido.getEstado() == EstadoSolicitacaoBiblioteca.PENDENTE) {
                imagens.excluirDoPedido(id);
                pedido.encerrar(EstadoSolicitacaoBiblioteca.EXPIRADA, null, null, null,
                        pedido.getCriadoEm().plus(Duration.ofDays(regras.getDiasPendente())));
            }
        }
        pedidos.flush();
        var limite = agora.minus(Duration.ofDays(regras.getDiasEncerrado()));
        var ids = pedidos.encerrados(limite, lote);
        if (!ids.isEmpty()) pedidos.excluirEncerrados(ids, limite);
    }
}

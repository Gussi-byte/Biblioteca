package com.library.demo.biblioteca.aplicacao;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import com.library.demo.biblioteca.configuracao.PropriedadesCriacaoBiblioteca;
import com.library.demo.biblioteca.dominio.*;
import com.library.demo.biblioteca.persistencia.*;
import com.library.demo.biblioteca.aplicacao.dto.PedidoBibliotecaResponse;
import com.library.demo.biblioteca.aplicacao.dto.PedidoBibliotecaResponse.*;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ConsultaSolicitacoesBiblioteca {
    private final SolicitacaoCriacaoBibliotecaRepository pedidos;
    private final BibliotecaRepository bibliotecas;
    private final ImagemBibliotecaRepository imagens;
    private final AcessoSolicitacoesBiblioteca acesso;
    private final PropriedadesCriacaoBiblioteca regras;
    private final Clock relogio;
    public ConsultaSolicitacoesBiblioteca(SolicitacaoCriacaoBibliotecaRepository pedidos,
            BibliotecaRepository bibliotecas, ImagemBibliotecaRepository imagens,
            AcessoSolicitacoesBiblioteca acesso, PropriedadesCriacaoBiblioteca regras, Clock relogio) {
        this.pedidos = pedidos; this.bibliotecas = bibliotecas; this.imagens = imagens;
        this.acesso = acesso; this.regras = regras; this.relogio = relogio;
    }
    public Situacao minhaSituacao(Authentication autenticacao) {
        Long conta = acesso.conta(autenticacao).getId();
        var pedido = pedidos.findBySolicitanteId(conta)
                .filter(p -> visivel(p) && estadoEfetivo(p) == EstadoSolicitacaoBiblioteca.PENDENTE).orElse(null);
        return new Situacao(regras.isHabilitada() && pedido == null,
                pedido == null ? null : converter(pedido, false));
    }
    public PedidoBibliotecaResponse meuPedido(Authentication autenticacao, UUID id) {
        Long conta = acesso.conta(autenticacao).getId();
        var pedido = obter(id);
        if (!pedido.getSolicitante().getId().equals(conta)) throw ausente();
        return converter(pedido, false);
    }
    public PedidoBibliotecaResponse detalhes(Authentication autenticacao, UUID id) {
        acesso.moderador(autenticacao);
        return converter(obter(id), true);
    }
    public Pagina pendentes(Authentication autenticacao, int pagina, int tamanho) {
        acesso.moderador(autenticacao);
        if (pagina < 0 || tamanho < 1 || tamanho > 24 || (long) pagina * tamanho > 10000)
            throw new IllegalArgumentException("Paginação inválida.");
        var resultado = pedidos.pendentesVigentes(EstadoSolicitacaoBiblioteca.PENDENTE,
                relogio.instant().minus(Duration.ofDays(regras.getDiasPendente())), PageRequest.of(pagina, tamanho));
        int ultima = Math.max(0, resultado.getTotalPages() - 1);
        if (pagina > ultima) {
            pagina = ultima;
            resultado = pedidos.pendentesVigentes(EstadoSolicitacaoBiblioteca.PENDENTE,
                    relogio.instant().minus(Duration.ofDays(regras.getDiasPendente())), PageRequest.of(pagina, tamanho));
        }
        var itens = resultado.map(this::converterResumo).getContent();
        return new Pagina(itens, pagina, Math.max(1, resultado.getTotalPages()),
                resultado.getTotalElements(), resultado.getTotalElements());
    }
    private PedidoBibliotecaResponse converterResumo(SolicitacaoCriacaoBiblioteca p) {
        var d = p.getDados();
        return new PedidoBibliotecaResponse(p.getId(), p.getChaveEnvio(), estadoEfetivo(p), p.getCriadoEm(),
                p.getCriadoEm().plus(Duration.ofDays(regras.getDiasPendente())), p.getDecididoEm(), p.getMotivo(),
                p.getBibliotecaId(), null, d.getNome(), d.getVisibilidade(), d.getDescricao(), d.getPais(),
                d.getCidade(), d.getRegiao(), d.getEndereco(), java.util.List.of(), false,
                p.getSolicitante().getNomeUsuario(), null, p.getCategoriaRecusa());
    }
    public PedidoBibliotecaResponse converter(SolicitacaoCriacaoBiblioteca p, boolean administrativo) {
        var d = p.getDados();
        String slug = p.getBibliotecaId() == null ? null
                : bibliotecas.findById(p.getBibliotecaId()).map(b -> b.getSlug()).orElse(null);
        return new PedidoBibliotecaResponse(p.getId(), p.getChaveEnvio(), estadoEfetivo(p), p.getCriadoEm(),
                p.getCriadoEm().plus(Duration.ofDays(regras.getDiasPendente())), p.getDecididoEm(), p.getMotivo(),
                p.getBibliotecaId(), slug, d.getNome(), d.getVisibilidade(), d.getDescricao(), d.getPais(),
                d.getCidade(), d.getRegiao(), d.getEndereco(),
                p.getHorarios().stream().map(h -> new Horario(h.getDia(), h.getInicio(), h.getFim())).toList(),
                estadoEfetivo(p) == EstadoSolicitacaoBiblioteca.PENDENTE && imagens.existsBySolicitacaoId(p.getId()),
                administrativo ? p.getSolicitante().getNomeUsuario() : null,
                administrativo ? p.getSolicitante().getEmail() : null, p.getCategoriaRecusa());
    }
    public void exigirImagemPendente(Authentication autenticacao, UUID id) {
        acesso.moderador(autenticacao);
        if (estadoEfetivo(obter(id)) != EstadoSolicitacaoBiblioteca.PENDENTE) throw ausente();
    }
    public SolicitacaoCriacaoBiblioteca obter(UUID id) {
        return pedidos.findById(id).filter(this::visivel).orElseThrow(this::ausente);
    }
    public boolean visivel(SolicitacaoCriacaoBiblioteca pedido) {
        var encerramento = pedido.getDecididoEm() == null
                ? pedido.getCriadoEm().plus(Duration.ofDays(regras.getDiasPendente())) : pedido.getDecididoEm();
        return encerramento.plus(Duration.ofDays(regras.getDiasEncerrado())).isAfter(relogio.instant());
    }
    private EstadoSolicitacaoBiblioteca estadoEfetivo(SolicitacaoCriacaoBiblioteca pedido) {
        return pedido.getEstado() == EstadoSolicitacaoBiblioteca.PENDENTE
                && !pedido.getCriadoEm().plus(Duration.ofDays(regras.getDiasPendente())).isAfter(relogio.instant())
                ? EstadoSolicitacaoBiblioteca.EXPIRADA : pedido.getEstado();
    }
    private ExcecaoRecursoNaoEncontrado ausente() {
        return new ExcecaoRecursoNaoEncontrado("Pedido não encontrado.");
    }
}

package com.library.demo.biblioteca.aplicacao;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import com.library.demo.biblioteca.aplicacao.dto.*;
import com.library.demo.biblioteca.configuracao.PropriedadesCriacaoBiblioteca;
import com.library.demo.biblioteca.dominio.*;
import com.library.demo.biblioteca.persistencia.*;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Uma transação confirma pedido/decisão, imagem e vínculo; nenhum SMTP participa dela. */
@Service
public class ServicoSolicitacoesBiblioteca {
    private final AcessoSolicitacoesBiblioteca acesso;
    private final CotasCriacaoBiblioteca cotas;
    private final UsuarioRepository usuarios;
    private final SolicitacaoCriacaoBibliotecaRepository pedidos;
    private final BibliotecaRepository bibliotecas;
    private final VinculoUsuarioBibliotecaRepository vinculos;
    private final ImagemBibliotecaRepository imagens;
    private final PreparadorImagemBiblioteca preparador;
    private final ConsultaSolicitacoesBiblioteca consulta;
    private final PropriedadesCriacaoBiblioteca regras;
    private final Clock relogio;
    public ServicoSolicitacoesBiblioteca(AcessoSolicitacoesBiblioteca acesso, CotasCriacaoBiblioteca cotas,
            UsuarioRepository usuarios, SolicitacaoCriacaoBibliotecaRepository pedidos, BibliotecaRepository bibliotecas,
            VinculoUsuarioBibliotecaRepository vinculos, ImagemBibliotecaRepository imagens,
            PreparadorImagemBiblioteca preparador, ConsultaSolicitacoesBiblioteca consulta,
            PropriedadesCriacaoBiblioteca regras, Clock relogio) {
        this.acesso = acesso; this.cotas = cotas; this.usuarios = usuarios; this.pedidos = pedidos;
        this.bibliotecas = bibliotecas; this.vinculos = vinculos; this.imagens = imagens;
        this.preparador = preparador; this.consulta = consulta; this.regras = regras; this.relogio = relogio;
    }

    @Transactional
    public PedidoBibliotecaResponse enviar(Authentication autenticacao, PedidoBibliotecaRequest entrada) {
        cotas.exigirHabilitada();
        Usuario conta = acesso.conta(autenticacao);
        if (entrada.chaveEnvio() == null) throw new IllegalArgumentException("Identifique o envio do pedido.");
        var dados = entrada.dados();
        var horarios = entrada.horariosValidados();
        byte[] foto = preparador.preparar(entrada.imagemBase64());
        String impressao = impressao(dados, horarios, foto);
        cotas.bloquear();
        Usuario solicitante = contaBloqueada(conta.getId());
        var repetido = pedidos.findBySolicitanteIdAndChaveEnvio(solicitante.getId(), entrada.chaveEnvio());
        if (repetido.isPresent()) {
            if (!consulta.visivel(repetido.get())) throw new ExcecaoRecursoNaoEncontrado("Pedido não encontrado.");
            if (!repetido.get().getImpressao().equals(impressao))
                throw new ExcecaoConflitoNegocio("Esta identificação já foi usada para outro conteúdo.");
            return consulta.converter(repetido.get(), false);
        }
        pedidos.findBySolicitanteId(solicitante.getId()).filter(this::venceu).ifPresent(this::expirar);
        pedidos.flush();
        cotas.validarEnvio(solicitante.getId(), foto.length);
        var pedido = new SolicitacaoCriacaoBiblioteca(solicitante, dados, horarios, relogio.instant());
        pedido.identificarEnvio(entrada.chaveEnvio(), impressao);
        pedidos.saveAndFlush(pedido);
        if (foto.length > 0) imagens.saveAndFlush(new ImagemBiblioteca(pedido.getId(), foto));
        return consulta.converter(pedido, false);
    }

    @Transactional
    public PedidoBibliotecaResponse decidir(Authentication autenticacao, UUID id, DecisaoBibliotecaRequest decisao) {
        Usuario moderador = acesso.moderador(autenticacao);
        cotas.exigirHabilitada();
        cotas.bloquear();
        var referencia = consulta.obter(id);
        Usuario solicitante = contaBloqueada(referencia.getSolicitante().getId());
        var pedido = pedidos.bloquear(id).orElseThrow(() -> new ExcecaoRecursoNaoEncontrado("Pedido não encontrado."));
        var destino = decisao.aprovar() ? EstadoSolicitacaoBiblioteca.APROVADA : EstadoSolicitacaoBiblioteca.RECUSADA;
        if (pedido.getEstado() != EstadoSolicitacaoBiblioteca.PENDENTE) {
            if (pedido.getEstado() != destino) throw new ExcecaoConflitoNegocio("O pedido já foi encerrado com outra decisão.");
            return consulta.converter(pedido, true);
        }
        if (venceu(pedido)) { expirar(pedido); return consulta.converter(pedido, true); }
        Long bibliotecaId = null;
        if (decisao.aprovar()) {
            if (decisao.classificacao() == null) throw new IllegalArgumentException("Classifique a biblioteca antes de aprovar.");
            cotas.validarAprovacao();
            var biblioteca = new Biblioteca(pedido.getDados().getNome(), "biblioteca-" + id.toString().replace("-", ""));
            biblioteca.inaugurar(solicitante, pedido.getDados(), decisao.classificacao(), pedido.getHorarios());
            biblioteca = bibliotecas.saveAndFlush(biblioteca);
            bibliotecaId = biblioteca.getId();
            vinculos.saveAndFlush(new VinculoUsuarioBiblioteca(solicitante, biblioteca, PerfilUsuario.GESTOR));
            final Long destinoImagem = bibliotecaId;
            imagens.findBySolicitacaoId(id).ifPresent(imagem -> imagem.aprovar(destinoImagem));
        } else {
            imagens.excluirDoPedido(id);
        }
        pedido.encerrar(destino, moderador.getId(), bibliotecaId, decisao.motivo(), decisao.categoriaRecusa(), relogio.instant());
        pedidos.flush();
        return consulta.converter(pedido, true);
    }

    @Transactional
    public PedidoBibliotecaResponse cancelar(Authentication autenticacao, UUID id) {
        Long conta = acesso.conta(autenticacao).getId();
        cotas.bloquear();
        var pedido = pedidos.bloquear(id).orElseThrow(() -> new ExcecaoRecursoNaoEncontrado("Pedido não encontrado."));
        if (!pedido.getSolicitante().getId().equals(conta)) throw new ExcecaoRecursoNaoEncontrado("Pedido não encontrado.");
        if (!consulta.visivel(pedido)) throw new ExcecaoRecursoNaoEncontrado("Pedido não encontrado.");
        if (pedido.getEstado() == EstadoSolicitacaoBiblioteca.CANCELADA) return consulta.converter(pedido, false);
        if (pedido.getEstado() == EstadoSolicitacaoBiblioteca.PENDENTE && venceu(pedido)) {
            expirar(pedido);
            return consulta.converter(pedido, false);
        }
        if (pedido.getEstado() != EstadoSolicitacaoBiblioteca.PENDENTE)
            throw new ExcecaoConflitoNegocio("Somente pedidos pendentes podem ser cancelados.");
        imagens.excluirDoPedido(id);
        pedido.encerrar(EstadoSolicitacaoBiblioteca.CANCELADA, null, null, null, relogio.instant());
        return consulta.converter(pedido, false);
    }
    private Usuario contaBloqueada(Long id) {
        return usuarios.findByIdForUpdate(id).filter(u -> Boolean.TRUE.equals(u.getAtivo()))
                .orElseThrow(() -> new ExcecaoConflitoNegocio("A conta do solicitante não está ativa."));
    }
    private boolean venceu(SolicitacaoCriacaoBiblioteca pedido) {
        return !pedido.getCriadoEm().plus(Duration.ofDays(regras.getDiasPendente())).isAfter(relogio.instant());
    }
    private void expirar(SolicitacaoCriacaoBiblioteca pedido) {
        imagens.excluirDoPedido(pedido.getId());
        pedido.encerrar(EstadoSolicitacaoBiblioteca.EXPIRADA, null, null, null,
                pedido.getCriadoEm().plus(Duration.ofDays(regras.getDiasPendente())));
    }
    private static String impressao(DadosBibliotecaSolicitada d, List<HorarioBibliotecaSolicitada> horarios, byte[] foto) {
        try {
            var hash = MessageDigest.getInstance("SHA-256");
            for (String texto : new String[]{d.getNome(), d.getVisibilidade().name(), d.getDescricao(),
                    d.getPais(), d.getCidade(), d.getRegiao(), d.getEndereco()}) {
                byte[] bytes = (texto == null ? "" : texto).getBytes(StandardCharsets.UTF_8);
                hash.update(java.nio.ByteBuffer.allocate(4).putInt(bytes.length).array());
                hash.update(bytes);
            }
            horarios.stream().sorted(java.util.Comparator.comparingInt(h -> h.getDia())).forEach(h ->
                hash.update((h.getDia() + ":" + h.getInicio() + "-" + h.getFim() + ";").getBytes(StandardCharsets.US_ASCII)));
            hash.update(foto);
            return HexFormat.of().formatHex(hash.digest());
        } catch (NoSuchAlgorithmException impossivel) { throw new IllegalStateException("SHA-256 indisponível.", impossivel); }
    }
}

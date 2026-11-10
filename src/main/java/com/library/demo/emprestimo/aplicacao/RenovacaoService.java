package com.library.demo.emprestimo.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.emprestimo.configuracao.PropriedadesRenovacao;
import com.library.demo.emprestimo.aplicacao.dto.RenovacaoDecisaoRequest;
import com.library.demo.emprestimo.aplicacao.dto.RenovacaoSolicitacaoRequest;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.SolicitacaoRenovacao;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.emprestimo.dominio.StatusSolicitacaoRenovacao;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.emprestimo.persistencia.SolicitacaoRenovacaoRepository;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;

/**
 * Aplica as regras de solicitação e decisão de renovação. Locks e validações
 * impedem pedido duplicado, prazo vencido ou renovação quando há reserva ativa.
 */
@Service
public class RenovacaoService {
  private final EmprestimoRepository emprestimos;
  private final SolicitacaoRenovacaoRepository pedidos;
  private final ReservaRepository reservas;
  private final ServicoNotificacao notificacoes;
  private final Clock clock;
  private final int diasRenovacao;
  private final ServicoBibliotecaAtual bibliotecaAtual;
  private final ServicoVinculoBiblioteca vinculos;

  public RenovacaoService(EmprestimoRepository emprestimos, SolicitacaoRenovacaoRepository pedidos,
      ReservaRepository reservas, ServicoNotificacao notificacoes, Clock clock,
      PropriedadesRenovacao propriedadesRenovacao,
      ServicoBibliotecaAtual bibliotecaAtual,
      ServicoVinculoBiblioteca vinculos) {
    this.emprestimos = emprestimos;
    this.pedidos = pedidos;
    this.reservas = reservas;
    this.notificacoes = notificacoes;
    this.clock = clock;
    this.diasRenovacao = propriedadesRenovacao.getPrazoDias();
    this.bibliotecaAtual = bibliotecaAtual;
    this.vinculos = vinculos;
  }

  /** Abre um pedido pendente somente para o dono de um empréstimo renovável. */
  @Transactional
  public RenovacaoSolicitacaoRequest solicitar(Long emprestimoId, Long usuarioId) {
    Emprestimo e = emprestimos.bloquearPorIdEBiblioteca(
            emprestimoId, bibliotecaAtual.obter().getId())
        .orElseThrow(() -> new IllegalArgumentException("Empréstimo não encontrado."));
    if (!e.getUsuario().getId().equals(usuarioId))
      throw new IllegalArgumentException("Empréstimo não encontrado.");
    validarRenovavel(e);
    if (pedidos.existsByEmprestimoIdAndStatus(emprestimoId, StatusSolicitacaoRenovacao.PENDENTE))
      throw new ExcecaoConflitoNegocio("Já existe uma renovação pendente para este empréstimo.");
    return dto(pedidos.save(new SolicitacaoRenovacao(e, LocalDateTime.now(clock))));
  }

  @Transactional(readOnly = true)
  public List<RenovacaoSolicitacaoRequest> meusPedidos(Long usuarioId) {
    return pedidos
        .findByEmprestimoUsuarioIdAndEmprestimoBibliotecaIdOrderBySolicitadoEmDesc(
            usuarioId, bibliotecaAtual.obter().getId())
        .stream().map(this::dto).toList();
  }

  @Transactional(readOnly = true)
  public List<RenovacaoSolicitacaoRequest> pendentes() {
    return pedidos.findByStatusAndEmprestimoBibliotecaIdOrderBySolicitadoEmAsc(
        StatusSolicitacaoRenovacao.PENDENTE,
        bibliotecaAtual.obter().getId()).stream().map(this::dto)
        .toList();
  }

  /** Aprova o pedido, altera o vencimento e comunica o leitor. */
  @Transactional
  public RenovacaoSolicitacaoRequest aprovar(Long id, RenovacaoDecisaoRequest decisao) {
    ContextoAnalise contexto = bloquearParaAnalise(id);
    Emprestimo e = contexto.emprestimo();
    SolicitacaoRenovacao pedido = contexto.pedido();
    if (pedido.getStatus() != StatusSolicitacaoRenovacao.PENDENTE)
      throw new ExcecaoConflitoNegocio("Solicitação já analisada.");
    validarRenovavel(e);
    LocalDate minimo = e.getDataDevolucaoPrevista().plusDays(1);
    LocalDate limite = e.getDataDevolucaoPrevista().plusDays(diasRenovacao);
    LocalDate nova = decisao == null ? null : decisao.novaDataDevolucao();
    if (nova == null)
      nova = limite;
    if (nova.isBefore(minimo) || nova.isAfter(limite))
      throw new IllegalArgumentException("Nova data deve ficar entre " + minimo + " e " + limite + ".");
    e.setDataDevolucaoPrevista(nova);
    pedido.aprovar(nova, decisao == null ? null : decisao.observacao(), LocalDateTime.now(clock));
    notificacoes.notificarRenovacaoAprovada(e, nova);
    return dto(pedido);
  }

  /** Encerra o pedido sem alterar o empréstimo e comunica a rejeição. */
  @Transactional
  public RenovacaoSolicitacaoRequest rejeitar(Long id, String motivo) {
    SolicitacaoRenovacao pedido = bloquearParaAnalise(id).pedido();
    pedido.rejeitar(motivo, LocalDateTime.now(clock));
    notificacoes.notificarRenovacaoRejeitada(pedido.getEmprestimo());
    return dto(pedido);
  }

  /** Mantém uma única ordem de locks para aprovação e rejeição. */
  private ContextoAnalise bloquearParaAnalise(Long id) {
    Long bibliotecaId = bibliotecaAtual.obter().getId();
    SolicitacaoRenovacao preliminar = pedidos
        .findByIdAndEmprestimoBibliotecaId(id, bibliotecaId)
        .orElseThrow(() -> new IllegalArgumentException("Solicitação não encontrada."));
    Emprestimo emprestimo = emprestimos.bloquearPorIdEBiblioteca(
        preliminar.getEmprestimo().getId(), bibliotecaId)
        .orElseThrow(() -> new IllegalArgumentException("Empréstimo não encontrado."));
    SolicitacaoRenovacao pedido = pedidos.bloquearPorIdEBiblioteca(id, bibliotecaId)
        .orElseThrow(() -> new IllegalArgumentException("Solicitação não encontrada."));
    return new ContextoAnalise(emprestimo, pedido);
  }

  private void validarRenovavel(Emprestimo e) {
    vinculos.bloquearVinculoAtivo(e.getUsuario());
    if (e.getStatus() != StatusEmprestimo.ATIVO)
      throw new ExcecaoConflitoNegocio("Somente empréstimos ativos podem ser renovados.");
    if (e.getDataDevolucaoPrevista().isBefore(LocalDate.now(clock)))
      throw new ExcecaoConflitoNegocio("Empréstimo em atraso exige atendimento da biblioteca.");
    if (reservas.existsByRegistroAcervoIdAndStatusIn(
        e.getRegistroAcervo().getId(),
        List.of(StatusReserva.PENDENTE, StatusReserva.APROVADA)))
      throw new ExcecaoConflitoNegocio("A obra possui reserva pendente ou aprovada.");
  }

  private RenovacaoSolicitacaoRequest dto(SolicitacaoRenovacao s) {
    Emprestimo e = s.getEmprestimo();
    LocalDate base = s.getDataDevolucaoAnterior();
    return new RenovacaoSolicitacaoRequest(s.getId(), e.getId(), e.getUsuario().getId(), e.getUsuario().getNomeUsuario(),
        e.getObra().getTitulo(), s.getStatus().name(), e.getDataDevolucaoPrevista(), s.getDataDevolucaoAnterior(),
        s.getNovaDataDevolucao(), base.plusDays(1), base.plusDays(diasRenovacao),
        s.getSolicitadoEm(), s.getAnalisadoEm(), s.getObservacao());
  }

  private record ContextoAnalise(Emprestimo emprestimo, SolicitacaoRenovacao pedido) {
  }
}

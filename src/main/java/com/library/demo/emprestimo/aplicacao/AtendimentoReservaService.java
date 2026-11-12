package com.library.demo.emprestimo.aplicacao;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.aplicacao.CirculacaoAcervoService;
import com.library.demo.acervo.aplicacao.CirculacaoAcervoService.ContextoCirculacao;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.persistencia.ObraRepository;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.emprestimo.aplicacao.dto.AtendimentoReservaRequest;
import com.library.demo.emprestimo.aplicacao.dto.AtendimentoReservaResponse;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.reserva.aplicacao.ReservaMapper;
import com.library.demo.reserva.aplicacao.ReservaService;
import com.library.demo.reserva.aplicacao.dto.ReservaResponse;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.usuario.dominio.Usuario;

/**
 * Converte uma reserva aprovada em empréstimo sem separar as mudanças de
 * reserva, exemplar e obra em transações diferentes.
 */
@Service
public class AtendimentoReservaService {

    private final ReservaRepository reservas;
    private final ReservaService reservaService;
    private final ReservaMapper reservaMapper;
    private final ObraRepository obras;
    private final EmprestimoRepository emprestimos;
    private final CirculacaoAcervoService circulacaoAcervo;
    private final SincronizadorAcervoLegado estruturaAcervo;
    private final ServicoBibliotecaAtual bibliotecaAtual;
    private final ServicoVinculoBiblioteca vinculos;
    private final ServicoNotificacao notificacoes;
    private final Clock clock;

    public AtendimentoReservaService(
            ReservaRepository reservas,
            ReservaService reservaService,
            ReservaMapper reservaMapper,
            ObraRepository obras,
            EmprestimoRepository emprestimos,
            CirculacaoAcervoService circulacaoAcervo,
            SincronizadorAcervoLegado estruturaAcervo,
            ServicoBibliotecaAtual bibliotecaAtual,
            ServicoVinculoBiblioteca vinculos,
            ServicoNotificacao notificacoes,
            Clock clock) {
        this.reservas = reservas;
        this.reservaService = reservaService;
        this.reservaMapper = reservaMapper;
        this.obras = obras;
        this.emprestimos = emprestimos;
        this.circulacaoAcervo = circulacaoAcervo;
        this.estruturaAcervo = estruturaAcervo;
        this.bibliotecaAtual = bibliotecaAtual;
        this.vinculos = vinculos;
        this.notificacoes = notificacoes;
        this.clock = clock;
    }

    /** Lista somente retiradas aprovadas e ainda válidas da biblioteca atual. */
    @Transactional
    public List<ReservaResponse> listarAprovadas() {
        reservaService.expirarVencidas();
        return reservas
                .findByStatusAndBibliotecaIdOrderByAprovadoEmAsc(
                        StatusReserva.APROVADA,
                        bibliotecaAtual.obter().getId())
                .stream()
                .map(reservaMapper::paraResposta)
                .toList();
    }

    /** Cria o empréstimo e encerra a reserva aprovada na mesma transação. */
    @Transactional
    public AtendimentoReservaResponse atender(
            Long reservaId,
            AtendimentoReservaRequest dados) {
        validarEntrada(reservaId, dados);

        Long bibliotecaId = bibliotecaAtual.obter().getId();
        Reserva reserva = reservas.bloquearPorIdEBiblioteca(reservaId, bibliotecaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reserva não encontrada."));
        LocalDateTime agora = LocalDateTime.now(clock);

        if (reserva.getStatus() != StatusReserva.APROVADA) {
            throw new ExcecaoConflitoNegocio(
                    "Somente reservas aprovadas podem gerar um empréstimo.");
        }
        if (reserva.estaExpiradaEm(agora)) {
            throw new ExcecaoConflitoNegocio(
                    "O prazo de retirada desta reserva já expirou.");
        }

        Usuario usuario = reserva.getUsuario();
        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw new ExcecaoConflitoNegocio(
                    "O usuário vinculado à reserva está inativo.");
        }
        vinculos.bloquearVinculoAtivo(usuario);

        Obra obra = obras.findByIdAndBibliotecaIdForUpdate(
                reserva.getObra().getId(),
                bibliotecaId)
                .orElseThrow(() -> new IllegalStateException(
                        "A obra vinculada à reserva não foi encontrada."));
        ContextoCirculacao contexto = circulacaoAcervo.bloquearPorObra(obra);
        validarVinculosDaReserva(reserva, obra, contexto, bibliotecaId);

        Exemplar exemplar = contexto.exemplar();
        if (obra.getStatus() != StatusObra.RESERVADO
                || emprestimos.existsByExemplarIdAndStatus(
                        exemplar.getId(), StatusEmprestimo.ATIVO)) {
            throw new ExcecaoConflitoNegocio(
                    "O exemplar reservado não está disponível para retirada.");
        }

        Emprestimo emprestimo = new Emprestimo();
        emprestimo.vincularAoAcervo(obra, contexto.registro(), exemplar);
        emprestimo.setUsuario(usuario);
        emprestimo.vincularAReserva(reserva);
        emprestimo.setDataEmprestimo(dados.dataEmprestimo());
        emprestimo.setDataDevolucaoPrevista(dados.dataDevolucaoPrevista());
        emprestimo.setObservacoes(limpar(dados.observacoes()));

        exemplar.emprestarReserva();
        circulacaoAcervo.salvar(exemplar);
        obra.setStatus(StatusObra.EMPRESTADO);
        obras.save(obra);
        estruturaAcervo.sincronizarStatusCom(obra);
        reserva.marcarComoAtendida(agora);
        reservas.save(reserva);

        Emprestimo salvo = emprestimos.save(emprestimo);
        notificacoes.notificarEmprestimoRealizado(salvo);

        return new AtendimentoReservaResponse(
                salvo.getId(),
                reserva.getId(),
                exemplar.getId(),
                salvo.getDataEmprestimo(),
                salvo.getDataDevolucaoPrevista());
    }

    private void validarEntrada(
            Long reservaId,
            AtendimentoReservaRequest dados) {
        if (reservaId == null || reservaId <= 0) {
            throw new IllegalArgumentException("A reserva é obrigatória.");
        }
        if (dados == null || dados.dataEmprestimo() == null
                || dados.dataDevolucaoPrevista() == null) {
            throw new IllegalArgumentException(
                    "As datas do empréstimo são obrigatórias.");
        }
        if (dados.dataDevolucaoPrevista().isBefore(dados.dataEmprestimo())) {
            throw new IllegalArgumentException(
                    "A previsão de devolução não pode ser anterior à data do empréstimo.");
        }
    }

    private void validarVinculosDaReserva(
            Reserva reserva,
            Obra obra,
            ContextoCirculacao contexto,
            Long bibliotecaId) {
        if (!bibliotecaId.equals(reserva.getBiblioteca().getId())
                || !mesmoId(obra.getId(), reserva.getObra().getId())
                || !mesmoId(
                        contexto.registro().getId(),
                        reserva.getRegistroAcervo().getId())) {
            throw new IllegalStateException(
                    "A reserva não corresponde ao acervo selecionado.");
        }
    }

    private boolean mesmoId(Long primeiro, Long segundo) {
        return primeiro != null && primeiro.equals(segundo);
    }

    private String limpar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}

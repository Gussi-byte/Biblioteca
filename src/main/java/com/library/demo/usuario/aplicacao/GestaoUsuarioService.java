package com.library.demo.usuario.aplicacao;

import static com.library.demo.usuario.aplicacao.UsuarioGestaoMapper.converter;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.emprestimo.aplicacao.EmprestimoService;
import com.library.demo.reserva.aplicacao.ReservaService;
import com.library.demo.emprestimo.persistencia.SolicitacaoRenovacaoRepository;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.notificacao.aplicacao.dto.NotificacaoResponse;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.usuario.aplicacao.dto.UsuarioGestaoResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioExclusaoResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioHistoricoResponse;
import com.library.demo.usuario.dominio.HistoricoGestaoUsuario;
import com.library.demo.usuario.dominio.RegrasReversaoGestaoUsuario;
import com.library.demo.usuario.dominio.RegrasGestaoUsuario;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.TipoAlteracaoGestaoUsuario;
import com.library.demo.usuario.persistencia.HistoricoGestaoUsuarioRepository;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Gerencia perfis e acessos dos usuários dentro da biblioteca atual. */
@Service
public class GestaoUsuarioService {

    private final VinculoUsuarioBibliotecaRepository vinculos;
    private final EmprestimoRepository emprestimos;
    private final ReservaRepository reservas;
    private final HistoricoGestaoUsuarioRepository historicoGestao;
    private final ServicoBibliotecaAtual bibliotecaAtual;
    private final ServicoNotificacao notificacoes;
    private final UsuarioRepository usuarios;
    private final SolicitacaoRenovacaoRepository renovacoes;
    private final ConsultaHistoricoUsuariosService consultasHistorico;
    private final EmprestimoService gestaoEmprestimos;
    private final ReservaService gestaoReservas;

    public GestaoUsuarioService(
            VinculoUsuarioBibliotecaRepository vinculos,
            EmprestimoRepository emprestimos,
            ReservaRepository reservas,
            HistoricoGestaoUsuarioRepository historicoGestao,
            ServicoBibliotecaAtual bibliotecaAtual,
            ServicoNotificacao notificacoes,
            UsuarioRepository usuarios,
            SolicitacaoRenovacaoRepository renovacoes,
            ConsultaHistoricoUsuariosService consultasHistorico,
            EmprestimoService gestaoEmprestimos,
            ReservaService gestaoReservas) {
        this.vinculos = vinculos;
        this.emprestimos = emprestimos;
        this.reservas = reservas;
        this.historicoGestao = historicoGestao;
        this.bibliotecaAtual = bibliotecaAtual;
        this.notificacoes = notificacoes;
        this.usuarios = usuarios;
        this.renovacoes = renovacoes;
        this.consultasHistorico = consultasHistorico;
        this.gestaoEmprestimos = gestaoEmprestimos;
        this.gestaoReservas = gestaoReservas;
    }

    @Transactional(readOnly = true)
    public UsuarioHistoricoResponse consultarHistorico(Long operadorId, Long usuarioId) {
        return consultasHistorico.consultarHistorico(operadorId, usuarioId);
    }

    @Transactional
    public UsuarioGestaoResponse alterarPerfil(
            Long operadorId,
            Long usuarioId,
            PerfilUsuario novoPerfil) {
        validarAlteracao(operadorId, usuarioId);
        if (novoPerfil == null) {
            throw new IllegalArgumentException("O perfil é obrigatório.");
        }
        if (novoPerfil == PerfilUsuario.GESTOR) {
            throw new ExcecaoConflitoNegocio("O cargo Gestor é exclusivo de quem criou a biblioteca.");
        }

        Biblioteca unidade = bibliotecaAtual.obter();
        Long bibliotecaId = unidade.getId();
        VinculoUsuarioBiblioteca operador = exigirOperador(
                operadorId,
                bibliotecaId);
        exigirAdministrador(operador);
        VinculoUsuarioBiblioteca alvo = buscarVinculo(usuarioId, bibliotecaId);
        protegerPerfil(operador, alvo);
        if (alvo.getPerfil() == novoPerfil) {
            return converter(alvo, operador);
        }

        PerfilUsuario perfilAnterior = alvo.getPerfil();
        alvo.alterarPerfil(novoPerfil);
        alvo = vinculos.saveAndFlush(alvo);
        historicoGestao.save(new HistoricoGestaoUsuario(
                unidade,
                alvo.getUsuario(),
                operador.getUsuario(),
                TipoAlteracaoGestaoUsuario.PERFIL,
                perfilAnterior.name(),
                novoPerfil.name()));
        return converter(alvo, operador);
    }

    @Transactional
    public UsuarioGestaoResponse alterarStatus(
            Long operadorId,
            Long usuarioId,
            boolean ativo) {
        validarAlteracao(operadorId, usuarioId);
        Biblioteca unidade = bibliotecaAtual.obter();
        Long bibliotecaId = unidade.getId();
        VinculoUsuarioBiblioteca operador = exigirOperador(
                operadorId,
                bibliotecaId);
        VinculoUsuarioBiblioteca alvo = buscarVinculo(usuarioId, bibliotecaId);
        protegerPerfil(operador, alvo);

        if (ativo && !Boolean.TRUE.equals(alvo.getUsuario().getAtivo())) {
            throw new ExcecaoConflitoNegocio(
                    "A conta global está inativa e não pode receber acesso.");
        }
        if (Boolean.TRUE.equals(alvo.getAtivo()) == ativo) {
            return converter(alvo, operador);
        }

        boolean estadoAnterior = Boolean.TRUE.equals(alvo.getAtivo());
        if (ativo) {
            alvo.ativar();
        } else {
            alvo.desativar();
        }
        alvo = vinculos.saveAndFlush(alvo);
        historicoGestao.save(new HistoricoGestaoUsuario(
                unidade,
                alvo.getUsuario(),
                operador.getUsuario(),
                TipoAlteracaoGestaoUsuario.STATUS,
                Boolean.toString(estadoAnterior),
                Boolean.toString(ativo)));
        return converter(alvo, operador);
    }

    @Transactional
    public NotificacaoResponse enviarMensagem(
            Long operadorId,
            Long usuarioId,
            String mensagem) {
        validarId(usuarioId, "usuário");
        Biblioteca unidade = bibliotecaAtual.obter();
        VinculoUsuarioBiblioteca operador = exigirOperador(
                operadorId,
                unidade.getId());
        VinculoUsuarioBiblioteca alvo = buscarVinculo(
                usuarioId,
                unidade.getId());
        if (!Boolean.TRUE.equals(alvo.getUsuario().getAtivo())) {
            throw new ExcecaoConflitoNegocio(
                    "A conta está desativada e não pode receber mensagens no sistema.");
        }
        return notificacoes.notificarAvisoAdministrativo(
                alvo.getUsuario(),
                operador.getUsuario(),
                mensagem);
    }

    @Transactional
    public void excluirConta(Long operadorId, Long usuarioId) {
        validarAlteracao(operadorId, usuarioId);
        Biblioteca unidade = bibliotecaAtual.obter();
        VinculoUsuarioBiblioteca operador = exigirOperador(
                operadorId,
                unidade.getId());
        exigirAdministrador(operador);
        VinculoUsuarioBiblioteca alvo = buscarVinculo(
                usuarioId,
                unidade.getId());
        protegerPerfil(operador, alvo);

        // Serializa a remoção com a entrada que também bloqueia a conta global.
        usuarios.findByIdForUpdate(usuarioId).orElseThrow(() ->
                new ExcecaoRecursoNaoEncontrado("Conta não encontrada."));
        String restricao = restricaoExclusao(operador, usuarioId, unidade.getId());
        if (restricao != null) {
            throw new ExcecaoConflitoNegocio(restricao);
        }

        if (operador.getPerfil() == PerfilUsuario.GESTOR) {
            gestaoReservas.encerrarDoUsuario(usuarioId);
            gestaoEmprestimos.descartarDoUsuario(usuarioId);
        } else {
            renovacoes.deleteByEmprestimoUsuarioIdAndEmprestimoBibliotecaId(usuarioId, unidade.getId());
            renovacoes.flush();
            emprestimos.deleteByUsuarioIdAndBibliotecaId(usuarioId, unidade.getId());
            emprestimos.flush();
            reservas.deleteByUsuarioIdAndBibliotecaId(usuarioId, unidade.getId());
            reservas.flush();
        }
        historicoGestao.deleteByUsuarioIdAndBibliotecaId(usuarioId, unidade.getId());
        historicoGestao.flush();
        vinculos.delete(alvo);
        vinculos.flush();
    }

    @Transactional(readOnly = true)
    public UsuarioExclusaoResponse consultarExclusao(
            Long operadorId,
            Long usuarioId) {
        validarAlteracao(operadorId, usuarioId);
        Biblioteca unidade = bibliotecaAtual.obter();
        VinculoUsuarioBiblioteca operador = exigirOperador(
                operadorId,
                unidade.getId());
        exigirAdministrador(operador);
        VinculoUsuarioBiblioteca alvo = buscarVinculo(
                usuarioId,
                unidade.getId());
        protegerPerfil(operador, alvo);

        String restricao = restricaoExclusao(operador, usuarioId, unidade.getId());
        return new UsuarioExclusaoResponse(
                restricao == null,
                restricao,
                operador.getPerfil() == PerfilUsuario.GESTOR);
    }

    private String restricaoExclusao(VinculoUsuarioBiblioteca operador, Long usuarioId, Long bibliotecaId) {
        return operador.getPerfil() == PerfilUsuario.GESTOR ? null : obterRestricaoExclusao(usuarioId, bibliotecaId);
    }

    private String obterRestricaoExclusao(Long usuarioId, Long bibliotecaId) {
        if (emprestimos.existsByUsuarioIdAndBibliotecaIdAndStatus(
                usuarioId, bibliotecaId, StatusEmprestimo.ATIVO)
                || reservas.existsByUsuarioIdAndBibliotecaIdAndStatusIn(
                        usuarioId, bibliotecaId, List.of(StatusReserva.PENDENTE, StatusReserva.APROVADA))) {
            return "Resolva os empréstimos ativos e as reservas em andamento antes de remover o vínculo.";
        }
        return null;
    }

    @Transactional
    public UsuarioGestaoResponse reverterAlteracao(
            Long operadorId,
            Long usuarioId,
            Long alteracaoId) {
        validarAlteracao(operadorId, usuarioId);
        validarId(alteracaoId, "alteração");
        Biblioteca unidade = bibliotecaAtual.obter();
        VinculoUsuarioBiblioteca operador = exigirOperador(
                operadorId,
                unidade.getId());
        exigirAdministrador(operador);
        VinculoUsuarioBiblioteca alvo = buscarVinculo(
                usuarioId,
                unidade.getId());
        protegerPerfil(operador, alvo);
        HistoricoGestaoUsuario alteracao = historicoGestao
                .findByIdAndUsuarioIdAndBibliotecaId(
                        alteracaoId,
                        usuarioId,
                        unidade.getId())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Alteração não encontrada para este usuário."));

        HistoricoGestaoUsuario maisRecente = historicoGestao
                .findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDescIdDesc(
                        usuarioId,
                        unidade.getId())
                .stream()
                .filter(item -> item.getTipo() == alteracao.getTipo())
                .findFirst()
                .orElseThrow(() -> new ExcecaoConflitoNegocio(
                        "A alteração não está mais disponível para reversão."));
        if (!RegrasReversaoGestaoUsuario.podeReverter(
                operador, alvo, alteracao, Objects.equals(maisRecente.getId(), alteracao.getId()))) {
            throw new ExcecaoConflitoNegocio(
                    "Somente a alteração vigente mais recente pode ser revertida.");
        }

        aplicarValorAnterior(alvo, alteracao);
        alvo = vinculos.saveAndFlush(alvo);
        alteracao.marcarRevertidoPor(operador.getUsuario());
        historicoGestao.saveAndFlush(alteracao);
        return converter(alvo, operador);
    }

    private VinculoUsuarioBiblioteca exigirOperador(
            Long operadorId,
            Long bibliotecaId) {
        return AcessoGestaoUsuario.exigirOperador(vinculos, operadorId, bibliotecaId);
    }

    private void exigirAdministrador(VinculoUsuarioBiblioteca operador) {
        if (!operador.getPerfil().podeAdministrar()) {
            throw new ExcecaoConflitoNegocio(
                    "Somente administradores e o gestor podem realizar esta ação.");
        }
    }

    private VinculoUsuarioBiblioteca buscarVinculo(
            Long usuarioId,
            Long bibliotecaId) {
        return vinculos.findByUsuarioIdAndBibliotecaId(usuarioId, bibliotecaId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Usuário não encontrado nesta unidade."));
    }

    private void protegerPerfil(VinculoUsuarioBiblioteca operador, VinculoUsuarioBiblioteca alvo) {
        if (!RegrasGestaoUsuario.podeAlterarAcesso(operador, alvo)) {
            throw new ExcecaoConflitoNegocio(
                    "O gestor está protegido e somente ele pode gerenciar administradores.");
        }
    }

    private void validarAlteracao(Long operadorId, Long usuarioId) {
        validarId(operadorId, "operador");
        validarId(usuarioId, "usuário");
        if (Objects.equals(operadorId, usuarioId)) {
            throw new ExcecaoConflitoNegocio(
                    "Não é permitido alterar o próprio perfil ou acesso por esta tela.");
        }
    }

    private void validarId(Long id, String campo) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("O identificador do " + campo + " é inválido.");
        }
    }

    private void aplicarValorAnterior(
            VinculoUsuarioBiblioteca alvo,
            HistoricoGestaoUsuario alteracao) {
        if (alteracao.getTipo() == TipoAlteracaoGestaoUsuario.PERFIL) {
            alvo.alterarPerfil(PerfilUsuario.valueOf(alteracao.getValorAnterior()));
            return;
        }
        if (Boolean.parseBoolean(alteracao.getValorAnterior())) {
            if (!Boolean.TRUE.equals(alvo.getUsuario().getAtivo())) {
                throw new ExcecaoConflitoNegocio(
                        "A conta global está inativa e não pode ser reativada.");
            }
            alvo.ativar();
        } else {
            alvo.desativar();
        }
    }

}

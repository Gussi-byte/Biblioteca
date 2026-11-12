package com.library.demo.usuario.aplicacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.emprestimo.persistencia.SolicitacaoRenovacaoRepository;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.notificacao.aplicacao.dto.NotificacaoResponse;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.usuario.aplicacao.dto.UsuarioGestaoResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioExclusaoResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioHistoricoItemResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioHistoricoResponse;
import com.library.demo.usuario.dominio.HistoricoGestaoUsuario;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.TipoAlteracaoGestaoUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.HistoricoGestaoUsuarioRepository;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Gerencia perfis e acessos dos usuários dentro da biblioteca atual. */
@Service
public class GestaoUsuarioService {

    private static final int LIMITE_HISTORICO = 30;

    private final VinculoUsuarioBibliotecaRepository vinculos;
    private final EmprestimoRepository emprestimos;
    private final ReservaRepository reservas;
    private final HistoricoGestaoUsuarioRepository historicoGestao;
    private final ServicoBibliotecaAtual bibliotecaAtual;
    private final ServicoNotificacao notificacoes;
    private final UsuarioRepository usuarios;
    private final SolicitacaoRenovacaoRepository renovacoes;

    public GestaoUsuarioService(
            VinculoUsuarioBibliotecaRepository vinculos,
            EmprestimoRepository emprestimos,
            ReservaRepository reservas,
            HistoricoGestaoUsuarioRepository historicoGestao,
            ServicoBibliotecaAtual bibliotecaAtual,
            ServicoNotificacao notificacoes,
            UsuarioRepository usuarios,
            SolicitacaoRenovacaoRepository renovacoes) {
        this.vinculos = vinculos;
        this.emprestimos = emprestimos;
        this.reservas = reservas;
        this.historicoGestao = historicoGestao;
        this.bibliotecaAtual = bibliotecaAtual;
        this.notificacoes = notificacoes;
        this.usuarios = usuarios;
        this.renovacoes = renovacoes;
    }

    @Transactional(readOnly = true)
    public List<UsuarioGestaoResponse> listar(Long operadorId) {
        Biblioteca unidade = bibliotecaAtual.obter();
        VinculoUsuarioBiblioteca operador = exigirOperador(
                operadorId,
                unidade.getId());
        return vinculos.findByBibliotecaIdOrderByUsuarioNomeUsuario(unidade.getId())
                .stream()
                .map(vinculo -> converter(vinculo, operador))
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioHistoricoResponse consultarHistorico(
            Long operadorId,
            Long usuarioId) {
        validarId(usuarioId, "usuário");
        Biblioteca unidade = bibliotecaAtual.obter();
        VinculoUsuarioBiblioteca operador = exigirOperador(
                operadorId,
                unidade.getId());
        VinculoUsuarioBiblioteca alvo = buscarVinculo(usuarioId, unidade.getId());

        List<UsuarioHistoricoItemResponse> itensEmprestimos = emprestimos
                .findTop20DistinctByUsuarioIdAndBibliotecaIdOrderByDataEmprestimoDescIdDesc(
                        usuarioId,
                        unidade.getId())
                .stream()
                .map(this::converterEmprestimo)
                .toList();
        List<UsuarioHistoricoItemResponse> itensReservas = reservas
                .findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDesc(
                        usuarioId,
                        unidade.getId())
                .stream()
                .map(this::converterReserva)
                .toList();
        List<HistoricoGestaoUsuario> alteracoes = historicoGestao
                .findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDescIdDesc(
                        usuarioId,
                        unidade.getId());
        Set<TipoAlteracaoGestaoUsuario> tiposEncontrados = new HashSet<>();
        List<UsuarioHistoricoItemResponse> itensGestao = alteracoes.stream()
                .map(alteracao -> converterAlteracao(
                        alteracao,
                        alvo,
                        operador,
                        tiposEncontrados.add(alteracao.getTipo())))
                .toList();

        List<UsuarioHistoricoItemResponse> itens = Stream
                .concat(
                        Stream.concat(
                                itensEmprestimos.stream(),
                                itensReservas.stream()),
                        itensGestao.stream())
                .sorted(this::compararHistoricoMaisRecente)
                .limit(LIMITE_HISTORICO)
                .toList();

        return new UsuarioHistoricoResponse(
                usuarioId,
                alvo.getUsuario().getNomeUsuario(),
                emprestimos.countByUsuarioIdAndBibliotecaId(
                        usuarioId,
                        unidade.getId()),
                reservas.countByUsuarioIdAndBibliotecaId(
                        usuarioId,
                        unidade.getId()),
                historicoGestao.countByUsuarioIdAndBibliotecaId(
                        usuarioId,
                        unidade.getId()),
                itens);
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

        Biblioteca unidade = bibliotecaAtual.obter();
        Long bibliotecaId = unidade.getId();
        VinculoUsuarioBiblioteca operador = exigirOperador(
                operadorId,
                bibliotecaId);
        exigirAdministrador(operador);
        VinculoUsuarioBiblioteca alvo = buscarVinculo(usuarioId, bibliotecaId);
        protegerAdministrador(alvo);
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
        protegerAdministrador(alvo);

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
        protegerAdministrador(alvo);

        // Serializa a remoção com a entrada que também bloqueia a conta global.
        usuarios.findByIdForUpdate(usuarioId).orElseThrow(() ->
                new ExcecaoRecursoNaoEncontrado("Conta não encontrada."));
        String restricao = obterRestricaoExclusao(usuarioId, unidade.getId());
        if (restricao != null) {
            throw new ExcecaoConflitoNegocio(restricao);
        }

        renovacoes.deleteByEmprestimoUsuarioIdAndEmprestimoBibliotecaId(usuarioId, unidade.getId());
        renovacoes.flush();
        emprestimos.deleteByUsuarioIdAndBibliotecaId(usuarioId, unidade.getId());
        emprestimos.flush();
        reservas.deleteByUsuarioIdAndBibliotecaId(usuarioId, unidade.getId());
        reservas.flush();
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
        protegerAdministrador(alvo);

        String restricao = obterRestricaoExclusao(usuarioId, unidade.getId());
        return new UsuarioExclusaoResponse(
                restricao == null,
                restricao);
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
        protegerAdministrador(alvo);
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
        if (!Objects.equals(maisRecente.getId(), alteracao.getId())
                || alteracao.getRevertidoEm() != null
                || !estadoAtual(alvo, alteracao.getTipo())
                        .equals(alteracao.getValorNovo())) {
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
        validarId(operadorId, "operador");
        VinculoUsuarioBiblioteca operador = vinculos
                .findByUsuarioIdAndBibliotecaIdAndAtivoTrue(
                        operadorId,
                        bibliotecaId)
                .orElseThrow(() -> new ExcecaoConflitoNegocio(
                        "O operador não possui acesso ativo à unidade atual."));
        if (operador.getPerfil() != PerfilUsuario.BIBLIOTECARIO
                && operador.getPerfil() != PerfilUsuario.ADMINISTRADOR) {
            throw new ExcecaoConflitoNegocio(
                    "O perfil atual não pode gerenciar usuários.");
        }
        return operador;
    }

    private void exigirAdministrador(VinculoUsuarioBiblioteca operador) {
        if (operador.getPerfil() != PerfilUsuario.ADMINISTRADOR) {
            throw new ExcecaoConflitoNegocio(
                    "Somente administradores podem alterar perfis.");
        }
    }

    private VinculoUsuarioBiblioteca buscarVinculo(
            Long usuarioId,
            Long bibliotecaId) {
        return vinculos.findByUsuarioIdAndBibliotecaId(usuarioId, bibliotecaId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Usuário não encontrado nesta unidade."));
    }

    private void protegerAdministrador(VinculoUsuarioBiblioteca alvo) {
        if (alvo.getPerfil() == PerfilUsuario.ADMINISTRADOR) {
            throw new ExcecaoConflitoNegocio(
                    "O perfil e o acesso de administradores estão protegidos nesta versão.");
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

    private UsuarioGestaoResponse converter(
            VinculoUsuarioBiblioteca vinculo,
            VinculoUsuarioBiblioteca operador) {
        Usuario usuario = vinculo.getUsuario();
        boolean contaAtiva = Boolean.TRUE.equals(usuario.getAtivo());
        boolean vinculoAtivo = Boolean.TRUE.equals(vinculo.getAtivo());
        boolean proprioUsuario = Objects.equals(
                usuario.getId(),
                operador.getUsuario().getId());
        boolean administradorProtegido = vinculo.getPerfil()
                == PerfilUsuario.ADMINISTRADOR;
        boolean operadorAdministrador = operador.getPerfil()
                == PerfilUsuario.ADMINISTRADOR;
        return new UsuarioGestaoResponse(
                usuario.getId(),
                usuario.getNomeUsuario(),
                usuario.getEmail(),
                usuario.getTelefone(),
                vinculo.getPerfil().name(),
                contaAtiva && vinculoAtivo,
                contaAtiva,
                vinculoAtivo,
                usuario.getCriadoEm(),
                vinculo.getAtualizadoEm(),
                usuario.getFotoPerfilUrlResolvida(),
                usuario.getGoogleSubject() != null
                        && !usuario.getGoogleSubject().isBlank(),
                operadorAdministrador
                        && !proprioUsuario
                        && !administradorProtegido,
                !proprioUsuario && !administradorProtegido,
                operadorAdministrador
                        && !proprioUsuario
                        && !administradorProtegido);
    }

    private UsuarioHistoricoItemResponse converterEmprestimo(
            Emprestimo emprestimo) {
        LocalDate data = emprestimo.getDataEmprestimo();
        return new UsuarioHistoricoItemResponse(
                "EMPRESTIMO",
                emprestimo.getId(),
                emprestimo.getObra().getTitulo(),
                emprestimo.getStatus().name(),
                data == null ? emprestimo.getCriadoEm() : data.atStartOfDay(),
                emprestimo.getDataDevolucaoPrevista(),
                null,
                false,
                false);
    }

    private UsuarioHistoricoItemResponse converterReserva(Reserva reserva) {
        LocalDateTime ocorridoEm = reserva.getCriadoEm();
        LocalDate limite = reserva.getExpiraEm() == null
                ? null
                : reserva.getExpiraEm().toLocalDate();
        return new UsuarioHistoricoItemResponse(
                "RESERVA",
                reserva.getId(),
                reserva.getObra().getTitulo(),
                reserva.getStatus().name(),
                ocorridoEm,
                limite,
                null,
                false,
                false);
    }

    private UsuarioHistoricoItemResponse converterAlteracao(
            HistoricoGestaoUsuario alteracao,
            VinculoUsuarioBiblioteca alvo,
            VinculoUsuarioBiblioteca operador,
            boolean maisRecenteDoTipo) {
        boolean revertido = alteracao.getRevertidoEm() != null;
        boolean administrador = operador.getPerfil() == PerfilUsuario.ADMINISTRADOR;
        boolean alvoProtegido = alvo.getPerfil() == PerfilUsuario.ADMINISTRADOR;
        boolean estadoCompativel = estadoAtual(alvo, alteracao.getTipo())
                .equals(alteracao.getValorNovo());
        boolean reversivel = administrador
                && maisRecenteDoTipo
                && !revertido
                && !alvoProtegido
                && estadoCompativel;
        String titulo = alteracao.getTipo() == TipoAlteracaoGestaoUsuario.PERFIL
                ? "Perfil alterado de " + alteracao.getValorAnterior()
                        + " para " + alteracao.getValorNovo()
                : (Boolean.parseBoolean(alteracao.getValorNovo())
                        ? "Acesso institucional reativado"
                        : "Acesso institucional suspenso");
        return new UsuarioHistoricoItemResponse(
                "GESTAO_" + alteracao.getTipo().name(),
                alteracao.getId(),
                titulo,
                revertido ? "REVERTIDA" : "APLICADA",
                alteracao.getCriadoEm(),
                null,
                alteracao.getOperador().getNomeUsuario(),
                revertido,
                reversivel);
    }

    private String estadoAtual(
            VinculoUsuarioBiblioteca alvo,
            TipoAlteracaoGestaoUsuario tipo) {
        return tipo == TipoAlteracaoGestaoUsuario.PERFIL
                ? alvo.getPerfil().name()
                : Boolean.toString(Boolean.TRUE.equals(alvo.getAtivo()));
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

    private int compararHistoricoMaisRecente(
            UsuarioHistoricoItemResponse primeiro,
            UsuarioHistoricoItemResponse segundo) {
        LocalDateTime dataPrimeiro = primeiro.ocorridoEm();
        LocalDateTime dataSegundo = segundo.ocorridoEm();
        if (dataPrimeiro == null) {
            return dataSegundo == null ? 0 : 1;
        }
        if (dataSegundo == null) {
            return -1;
        }
        return dataSegundo.compareTo(dataPrimeiro);
    }
}

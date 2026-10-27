package com.library.demo.usuario.aplicacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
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
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.usuario.aplicacao.dto.UsuarioGestaoResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioHistoricoItemResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioHistoricoResponse;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;

/** Gerencia perfis e acessos dos usuários dentro da biblioteca atual. */
@Service
public class GestaoUsuarioService {

    private static final int LIMITE_HISTORICO = 30;

    private final VinculoUsuarioBibliotecaRepository vinculos;
    private final EmprestimoRepository emprestimos;
    private final ReservaRepository reservas;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public GestaoUsuarioService(
            VinculoUsuarioBibliotecaRepository vinculos,
            EmprestimoRepository emprestimos,
            ReservaRepository reservas,
            ServicoBibliotecaAtual bibliotecaAtual) {
        this.vinculos = vinculos;
        this.emprestimos = emprestimos;
        this.reservas = reservas;
        this.bibliotecaAtual = bibliotecaAtual;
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
        exigirOperador(operadorId, unidade.getId());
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

        List<UsuarioHistoricoItemResponse> itens = Stream
                .concat(itensEmprestimos.stream(), itensReservas.stream())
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

        Long bibliotecaId = bibliotecaAtual.obter().getId();
        VinculoUsuarioBiblioteca operador = exigirOperador(
                operadorId,
                bibliotecaId);
        exigirAdministrador(operador);
        VinculoUsuarioBiblioteca alvo = buscarVinculo(usuarioId, bibliotecaId);
        protegerAdministrador(alvo);
        if (alvo.getPerfil() == novoPerfil) {
            return converter(alvo, operador);
        }

        alvo.alterarPerfil(novoPerfil);
        return converter(vinculos.saveAndFlush(alvo), operador);
    }

    @Transactional
    public UsuarioGestaoResponse alterarStatus(
            Long operadorId,
            Long usuarioId,
            boolean ativo) {
        validarAlteracao(operadorId, usuarioId);
        Long bibliotecaId = bibliotecaAtual.obter().getId();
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

        if (ativo) {
            alvo.ativar();
        } else {
            alvo.desativar();
        }
        return converter(vinculos.saveAndFlush(alvo), operador);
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
                !proprioUsuario && !administradorProtegido);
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
                emprestimo.getDataDevolucaoPrevista());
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
                limite);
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

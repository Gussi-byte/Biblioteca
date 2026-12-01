package com.library.demo.usuario.aplicacao;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.usuario.aplicacao.dto.UsuarioHistoricoItemResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioHistoricoResponse;
import com.library.demo.usuario.dominio.HistoricoGestaoUsuario;
import com.library.demo.usuario.dominio.TipoAlteracaoGestaoUsuario;
import com.library.demo.usuario.persistencia.HistoricoGestaoUsuarioRepository;

/** Lê o histórico institucional sem executar comandos de gestão ou alterar os registros. */
@Service
public class ConsultaHistoricoUsuariosService {
    private static final int LIMITE_HISTORICO = 30;
    private final VinculoUsuarioBibliotecaRepository vinculos;
    private final EmprestimoRepository emprestimos;
    private final ReservaRepository reservas;
    private final HistoricoGestaoUsuarioRepository historicoGestao;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public ConsultaHistoricoUsuariosService(VinculoUsuarioBibliotecaRepository vinculos,
            EmprestimoRepository emprestimos, ReservaRepository reservas,
            HistoricoGestaoUsuarioRepository historicoGestao, ServicoBibliotecaAtual bibliotecaAtual) {
        this.vinculos = vinculos;
        this.emprestimos = emprestimos;
        this.reservas = reservas;
        this.historicoGestao = historicoGestao;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    @Transactional(readOnly = true)
    public UsuarioHistoricoResponse consultarHistorico(
            Long operadorId,
            Long usuarioId) {
        if (usuarioId == null || usuarioId <= 0) {
            throw new IllegalArgumentException("O identificador do usuário é inválido.");
        }
        Biblioteca unidade = bibliotecaAtual.obter();
        VinculoUsuarioBiblioteca operador = AcessoGestaoUsuario.exigirOperador(
                vinculos, operadorId, unidade.getId());
        VinculoUsuarioBiblioteca alvo = vinculos.findByUsuarioIdAndBibliotecaId(usuarioId, unidade.getId())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado("Usuário não encontrado nesta unidade."));

        List<UsuarioHistoricoItemResponse> itensEmprestimos = emprestimos
                .findTop20DistinctByUsuarioIdAndBibliotecaIdOrderByDataEmprestimoDescIdDesc(
                        usuarioId,
                        unidade.getId())
                .stream()
                .map(UsuarioHistoricoMapper::converterEmprestimo)
                .toList();
        List<UsuarioHistoricoItemResponse> itensReservas = reservas
                .findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDesc(
                        usuarioId,
                        unidade.getId())
                .stream()
                .map(UsuarioHistoricoMapper::converterReserva)
                .toList();
        List<HistoricoGestaoUsuario> alteracoes = historicoGestao
                .findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDescIdDesc(
                        usuarioId,
                        unidade.getId());
        Set<TipoAlteracaoGestaoUsuario> tiposEncontrados = new HashSet<>();
        List<UsuarioHistoricoItemResponse> itensGestao = alteracoes.stream()
                .map(alteracao -> UsuarioHistoricoMapper.converterAlteracao(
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
                .sorted(UsuarioHistoricoMapper::compararHistoricoMaisRecente)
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

}

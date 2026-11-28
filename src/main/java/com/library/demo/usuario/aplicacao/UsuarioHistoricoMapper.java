package com.library.demo.usuario.aplicacao;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.usuario.aplicacao.dto.UsuarioHistoricoItemResponse;
import com.library.demo.usuario.dominio.HistoricoGestaoUsuario;
import com.library.demo.usuario.dominio.RegrasReversaoGestaoUsuario;
import com.library.demo.usuario.dominio.TipoAlteracaoGestaoUsuario;

/** Projeta os eventos no contrato existente, sem acessar repositórios. */
final class UsuarioHistoricoMapper {
    private UsuarioHistoricoMapper() { }

    static UsuarioHistoricoItemResponse converterEmprestimo(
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

    static UsuarioHistoricoItemResponse converterReserva(Reserva reserva) {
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

    static UsuarioHistoricoItemResponse converterAlteracao(
            HistoricoGestaoUsuario alteracao,
            VinculoUsuarioBiblioteca alvo,
            VinculoUsuarioBiblioteca operador,
            boolean maisRecenteDoTipo) {
        boolean revertido = alteracao.getRevertidoEm() != null;
        boolean reversivel = RegrasReversaoGestaoUsuario.podeReverter(
                operador, alvo, alteracao, maisRecenteDoTipo);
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

    static int compararHistoricoMaisRecente(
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

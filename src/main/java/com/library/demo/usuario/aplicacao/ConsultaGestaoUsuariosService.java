package com.library.demo.usuario.aplicacao;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.usuario.aplicacao.dto.UsuariosGestaoPaginaResponse;
import com.library.demo.usuario.aplicacao.dto.UsuariosGestaoPaginaResponse.Resumo;
import com.library.demo.usuario.dominio.PerfilUsuario;

/** Consulta filtrada e limitada no banco, separada das alterações de usuários. */
@Service
public class ConsultaGestaoUsuariosService {
    private static final int TAMANHO_MAXIMO = 15;
    private final VinculoUsuarioBibliotecaRepository vinculos;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public ConsultaGestaoUsuariosService(
            VinculoUsuarioBibliotecaRepository vinculos, ServicoBibliotecaAtual bibliotecaAtual) {
        this.vinculos = vinculos;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    @Transactional(readOnly = true)
    public UsuariosGestaoPaginaResponse listar(
            Long operadorId, int pagina, int tamanho, String busca, String perfil, String status) {
        if (pagina < 0 || tamanho < 1 || tamanho > TAMANHO_MAXIMO
                || (long) pagina * tamanho > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Página inválida ou tamanho fora do limite de 1 a 15 usuários.");
        }
        String termo = busca == null ? "" : busca.strip();
        if (termo.length() > 120) throw new IllegalArgumentException("A busca deve ter até 120 caracteres.");
        @Nullable PerfilUsuario perfilFiltrado = validarPerfil(perfil);
        @Nullable Boolean ativo = validarStatus(status);
        Long bibliotecaId = bibliotecaAtual.obter().getId();
        var operador = AcessoGestaoUsuario.exigirOperador(vinculos, operadorId, bibliotecaId);
        String padrao = "%" + Normalizer.normalize(termo, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        var resultado = vinculos.consultarGestao(
                bibliotecaId, padrao, perfilFiltrado, ativo, PageRequest.of(pagina, tamanho));
        if (pagina > 0 && pagina >= resultado.getTotalPages()) {
            pagina = Math.max(0, resultado.getTotalPages() - 1);
            if (resultado.getTotalElements() > 0) {
                resultado = vinculos.consultarGestao(
                        bibliotecaId, padrao, perfilFiltrado, ativo, PageRequest.of(pagina, tamanho));
            }
        }
        var totais = vinculos.resumirGestao(bibliotecaId,
                List.of(PerfilUsuario.BIBLIOTECARIO, PerfilUsuario.ADMINISTRADOR, PerfilUsuario.GESTOR));
        return new UsuariosGestaoPaginaResponse(
                resultado.getContent().stream().map(vinculo -> UsuarioGestaoMapper.converter(vinculo, operador)).toList(),
                pagina, tamanho, resultado.getTotalElements(), Math.max(1, resultado.getTotalPages()),
                new Resumo(totais.getTotal(), totais.getAtivos(), totais.getEquipe(),
                        totais.getTotal() - totais.getAtivos()));
    }

    private @Nullable PerfilUsuario validarPerfil(String valor) {
        if (valor == null || valor.isBlank()) return null;
        try {
            return PerfilUsuario.valueOf(valor);
        } catch (IllegalArgumentException erro) {
            throw new IllegalArgumentException("Perfil de usuário inválido.");
        }
    }

    private @Nullable Boolean validarStatus(String valor) {
        if (valor == null || valor.isBlank()) return null;
        return switch (valor) {
            case "ativo" -> true;
            case "suspenso" -> false;
            default -> throw new IllegalArgumentException("Estado do acesso inválido.");
        };
    }
}

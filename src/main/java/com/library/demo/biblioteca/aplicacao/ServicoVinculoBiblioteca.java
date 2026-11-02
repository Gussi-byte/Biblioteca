package com.library.demo.biblioteca.aplicacao;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.dominio.ExcecaoAcessoBiblioteca;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;

/** Centraliza a criação e a validação dos vínculos institucionais. */
@Service
public class ServicoVinculoBiblioteca {

    private final VinculoUsuarioBibliotecaRepository vinculos;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public ServicoVinculoBiblioteca(
            VinculoUsuarioBibliotecaRepository vinculos,
            ServicoBibliotecaAtual bibliotecaAtual) {
        this.vinculos = vinculos;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    /** Cria o vínculo ausente sem reativar ou alterar um vínculo já existente. */
    @Transactional
    public VinculoUsuarioBiblioteca garantirVinculoAtual(Usuario usuario) {
        validarUsuarioPersistido(usuario);
        Biblioteca biblioteca = bibliotecaAtual.obter();

        return vinculos.findByUsuarioIdAndBibliotecaId(
                usuario.getId(), biblioteca.getId())
                .orElseGet(() -> vinculos.save(new VinculoUsuarioBiblioteca(
                        usuario,
                        biblioteca,
                        perfilInicial(usuario, biblioteca))));
    }

    /** Obtém o vínculo atual mesmo quando o acesso institucional está suspenso. */
    @Transactional(readOnly = true)
    public VinculoUsuarioBiblioteca obterVinculoAtual(Usuario usuario) {
        validarUsuarioPersistido(usuario);
        Biblioteca biblioteca = bibliotecaAtual.obter();

        return vinculos.findByUsuarioIdAndBibliotecaId(
                usuario.getId(), biblioteca.getId())
                .orElseThrow(() -> new ExcecaoAcessoBiblioteca(
                        "A conta não possui vínculo com esta biblioteca."));
    }

    /** Exige um vínculo ativo com a biblioteca configurada para a requisição. */
    @Transactional(readOnly = true)
    public VinculoUsuarioBiblioteca exigirVinculoAtivo(Usuario usuario) {
        validarUsuarioPersistido(usuario);
        Biblioteca biblioteca = bibliotecaAtual.obter();

        return vinculos.findByUsuarioIdAndBibliotecaIdAndAtivoTrue(
                usuario.getId(), biblioteca.getId())
                .orElseThrow(() -> new ExcecaoAcessoBiblioteca(
                        "A conta não possui vínculo ativo com esta biblioteca."));
    }

    /** Lista somente contas ativas vinculadas à biblioteca da requisição. */
    @Transactional(readOnly = true)
    public List<Usuario> listarUsuariosAtivosDaBibliotecaAtual() {
        return vinculos
                .findByBibliotecaIdAndAtivoTrueOrderByUsuarioNomeUsuario(
                        bibliotecaAtual.obter().getId())
                .stream()
                .map(vinculo -> Objects.requireNonNull(
                        vinculo,
                        "A consulta de vínculos não deve retornar elementos nulos.")
                        .getUsuario())
                .filter(usuario -> Boolean.TRUE.equals(usuario.getAtivo()))
                .toList();
    }

    private PerfilUsuario perfilInicial(
            Usuario usuario,
            Biblioteca biblioteca) {
        if (!bibliotecaAtual.ehBibliotecaPadrao(biblioteca)) {
            return PerfilUsuario.LEITOR;
        }

        return usuario.getPerfil() == null
                ? PerfilUsuario.LEITOR
                : usuario.getPerfil();
    }

    private void validarUsuarioPersistido(Usuario usuario) {
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalArgumentException(
                    "O usuário precisa estar persistido antes de receber um vínculo.");
        }
    }
}

package com.library.demo.usuario.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.usuario.dto.AtualizacaoPerfilDTO;
import com.library.demo.usuario.dto.CadastroUsuarioDTO;
import com.library.demo.usuario.dto.UsuarioRespostaDTO;
import com.library.demo.usuario.model.PerfilUsuario;
import com.library.demo.usuario.model.RegrasUsuario;
import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.repository.UsuarioRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/**
 * Cadastra e atualiza contas locais: valida e normaliza os dados, verifica
 * unicidade, aplica BCrypt no cadastro e preserva os campos protegidos.
 */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder codificadorSenha;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder codificadorSenha) {
        this.usuarioRepository = usuarioRepository;
        this.codificadorSenha = codificadorSenha;
    }

    /** Cadastra uma conta local e devolve somente os campos seguros do perfil. */
    @Transactional
    public UsuarioRespostaDTO cadastrar(CadastroUsuarioDTO dados) {
        validarDados(dados);

        String emailNormalizado = RegrasUsuario.normalizarEmail(dados.getEmail());
        String nomeNormalizado = RegrasUsuario.normalizarNome(dados.getNomeUsuario());

        validarDisponibilidade(emailNormalizado, nomeNormalizado);

        Usuario usuario = new Usuario();
        usuario.setNomeUsuario(nomeNormalizado);
        usuario.setEmail(emailNormalizado);
        usuario.setSenha(codificadorSenha.encode(dados.getSenha()));
        usuario.setTelefone(RegrasUsuario.normalizarTelefone(dados.getTelefone()));
        usuario.setPerfil(PerfilUsuario.LEITOR);
        usuario.setAtivo(true);

        return converterParaResposta(usuarioRepository.save(usuario));
    }

    /** Converte a entidade autenticada para a resposta pública do perfil. */
    @Transactional(readOnly = true)
    public UsuarioRespostaDTO buscarPerfil(Usuario usuarioAutenticado) {
        return converterParaResposta(usuarioAutenticado);
    }

    /** Atualiza somente os dados pessoais permitidos da própria conta. */
    @Transactional
    public UsuarioRespostaDTO atualizarPerfil(
            Long usuarioId,
            AtualizacaoPerfilDTO dados) {
        if (usuarioId == null) {
            throw new IllegalArgumentException(
                    "Não foi possível identificar o usuário autenticado.");
        }
        validarAtualizacao(dados);

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Usuário não encontrado."));
        String email = RegrasUsuario.normalizarEmail(dados.getEmail());
        String nome = RegrasUsuario.normalizarNome(dados.getNomeUsuario());

        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(
                email, usuarioId)) {
            throw new ExcecaoConflitoNegocio(
                    "Já existe uma conta cadastrada com este e-mail.");
        }
        if (usuarioRepository.existsByNomeUsuarioIgnoreCaseAndIdNot(
                nome, usuarioId)) {
            throw new ExcecaoConflitoNegocio(
                    "Este nome de usuário já está em uso.");
        }

        usuario.setNomeUsuario(nome);
        usuario.setEmail(email);
        usuario.setTelefone(
                RegrasUsuario.normalizarTelefone(dados.getTelefone()));

        return converterParaResposta(usuarioRepository.saveAndFlush(usuario));
    }

    private void validarAtualizacao(AtualizacaoPerfilDTO dados) {
        if (dados == null) {
            throw new IllegalArgumentException(
                    "Os dados do perfil são obrigatórios.");
        }

        String nome = RegrasUsuario.normalizarNome(dados.getNomeUsuario());
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome de usuário é obrigatório.");
        }
        if (nome.length() < RegrasUsuario.NOME_MINIMO
                || nome.length() > RegrasUsuario.NOME_MAXIMO) {
            throw new IllegalArgumentException(
                    "O nome deve possuir entre 2 e 80 caracteres.");
        }

        String email = RegrasUsuario.normalizarEmail(dados.getEmail());
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("O e-mail é obrigatório.");
        }
        if (!RegrasUsuario.emailValido(email)) {
            throw new IllegalArgumentException("Informe um e-mail válido.");
        }
        if (!RegrasUsuario.telefoneValido(dados.getTelefone())) {
            throw new IllegalArgumentException(
                    "Informe um telefone válido com DDD.");
        }
    }

    private void validarDados(CadastroUsuarioDTO dados) {
        if (dados == null) {
            throw new IllegalArgumentException(
                    "Os dados do cadastro são obrigatórios.");
        }

        String nome = RegrasUsuario.normalizarNome(dados.getNomeUsuario());
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome de usuário é obrigatório.");
        }
        if (nome.length() < RegrasUsuario.NOME_MINIMO
                || nome.length() > RegrasUsuario.NOME_MAXIMO) {
            throw new IllegalArgumentException(
                    "O nome deve possuir entre 2 e 80 caracteres.");
        }

        String email = RegrasUsuario.normalizarEmail(dados.getEmail());
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("O e-mail é obrigatório.");
        }
        if (!RegrasUsuario.emailValido(email)) {
            throw new IllegalArgumentException("Informe um e-mail válido.");
        }

        String senha = dados.getSenha();
        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("A senha é obrigatória.");
        }
        if (senha.length() < RegrasUsuario.SENHA_MINIMA) {
            throw new IllegalArgumentException(
                    "A senha deve possuir pelo menos 8 caracteres.");
        }
        if (!RegrasUsuario.senhaCompativelComBcrypt(senha)) {
            throw new IllegalArgumentException(
                    "A senha deve possuir no máximo 72 bytes.");
        }
        if (!RegrasUsuario.telefoneValido(dados.getTelefone())) {
            throw new IllegalArgumentException(
                    "Informe um telefone válido com DDD.");
        }
    }

    private void validarDisponibilidade(String email, String nomeUsuario) {
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ExcecaoConflitoNegocio(
                    "Já existe uma conta cadastrada com este e-mail.");
        }
        if (usuarioRepository.existsByNomeUsuarioIgnoreCase(nomeUsuario)) {
            throw new ExcecaoConflitoNegocio(
                    "Este nome de usuário já está em uso.");
        }
    }

    private UsuarioRespostaDTO converterParaResposta(Usuario usuario) {
        return new UsuarioRespostaDTO(
                usuario.getId(),
                usuario.getNomeUsuario(),
                usuario.getEmail(),
                usuario.getTelefone(),
                usuario.getPerfil().name(),
                usuario.getAtivo(),
                usuario.getCriadoEm(),
                usuario.getAtualizadoEm(),
                usuario.getFotoPerfilUrlResolvida(),
                usuario.getFotoPerfilUrl() != null
                        && !usuario.getFotoPerfilUrl().isBlank(),
                usuario.getGoogleSubject() != null
                        && !usuario.getGoogleSubject().isBlank());
    }
}

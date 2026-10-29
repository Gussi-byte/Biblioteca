package com.library.demo.usuario.aplicacao;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.usuario.aplicacao.dto.PerfilAtualizacaoRequest;
import com.library.demo.usuario.aplicacao.dto.UsuarioCriacaoRequest;
import com.library.demo.usuario.aplicacao.dto.UsuarioResponse;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.RegrasUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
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
    private final ServicoVinculoBiblioteca servicoVinculo;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder codificadorSenha,
            ServicoVinculoBiblioteca servicoVinculo) {
        this.usuarioRepository = usuarioRepository;
        this.codificadorSenha = codificadorSenha;
        this.servicoVinculo = servicoVinculo;
    }

    /** Cadastra uma conta local e devolve somente os campos seguros do perfil. */
    @Transactional
    public UsuarioResponse cadastrar(UsuarioCriacaoRequest dados) {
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

        Usuario usuarioSalvo = usuarioRepository.save(usuario);
        VinculoUsuarioBiblioteca vinculo =
                servicoVinculo.garantirVinculoAtual(usuarioSalvo);
        return converterParaResposta(usuarioSalvo, vinculo.getPerfil());
    }

    /** Converte a entidade autenticada para a resposta pública do perfil. */
    @Transactional(readOnly = true)
    public UsuarioResponse buscarPerfil(Usuario usuarioAutenticado) {
        PerfilUsuario perfil = servicoVinculo
                .obterVinculoAtual(usuarioAutenticado)
                .getPerfil();
        return converterParaResposta(usuarioAutenticado, perfil);
    }

    /** Atualiza somente os dados pessoais permitidos da própria conta. */
    @Transactional
    public UsuarioResponse atualizarPerfil(
            Long usuarioId,
            PerfilAtualizacaoRequest dados) {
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

        Usuario usuarioSalvo = usuarioRepository.saveAndFlush(usuario);
        PerfilUsuario perfil = servicoVinculo
                .obterVinculoAtual(usuarioSalvo)
                .getPerfil();
        return converterParaResposta(usuarioSalvo, perfil);
    }

    private void validarAtualizacao(PerfilAtualizacaoRequest dados) {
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
        if (!RegrasUsuario.nomeValido(nome)) {
            throw new IllegalArgumentException(
                    "O nome não pode conter marcação ou caracteres de controle.");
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

    private void validarDados(UsuarioCriacaoRequest dados) {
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
        if (!RegrasUsuario.nomeValido(nome)) {
            throw new IllegalArgumentException(
                    "O nome não pode conter marcação ou caracteres de controle.");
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

    private UsuarioResponse converterParaResposta(
            Usuario usuario,
            PerfilUsuario perfilInstitucional) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNomeUsuario(),
                usuario.getEmail(),
                usuario.getTelefone(),
                perfilInstitucional.name(),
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

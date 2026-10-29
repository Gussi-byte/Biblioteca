package com.library.demo.usuario.aplicacao;

import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.dominio.ExcecaoAcessoBiblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.RegrasUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/**
 * Implementa login, cadastro e vínculo por Google. Valida a identidade OIDC,
 * preserva a unicidade de e-mail/subject e nunca vincula contas implicitamente.
 */
@Service
public class GoogleAccountService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder codificadorSenha;
    private final ServicoVinculoBiblioteca servicoVinculo;

    public GoogleAccountService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder codificadorSenha,
            ServicoVinculoBiblioteca servicoVinculo) {
        this.usuarioRepository = usuarioRepository;
        this.codificadorSenha = codificadorSenha;
        this.servicoVinculo = servicoVinculo;
    }

    /** Autentica apenas contas já vinculadas; e-mail igual exige vínculo explícito. */
    @Transactional(readOnly = true)
    public Usuario autenticar(
            String googleSubject,
            String email,
            Boolean emailVerificado) {
        return autenticar(googleSubject, email, emailVerificado, null);
    }

    @Transactional
    public Usuario autenticar(
            String googleSubject,
            String email,
            Boolean emailVerificado,
            String fotoGoogleUrl) {

        IdentidadeGoogle identidade = validarIdentidadeGoogle(
                googleSubject, email, emailVerificado);

        Usuario vinculado = usuarioRepository
                .findByGoogleSubject(identidade.subject())
                .orElse(null);

        if (vinculado != null) {
            validarContaAtiva(vinculado);
            validarAcessoInstitucional(vinculado);
            atualizarFotoGoogle(vinculado, fotoGoogleUrl);
            return vinculado;
        }

        Usuario existente = usuarioRepository
                .findByEmailIgnoreCase(identidade.email())
                .orElse(null);

        if (existente != null) {
            validarContaAtiva(existente);

            throw falha("google_vinculo_necessario",
                    "Entre com sua senha e vincule o Google no seu perfil.");
        }

        throw falha("google_cadastro_necessario",
                "Esta conta ainda não foi cadastrada. Use a tela de cadastro.");
    }

    /** Cria uma conta Google nova quando subject e e-mail ainda estão livres. */
    @Transactional
    public Usuario cadastrar(
            String googleSubject,
            String email,
            Boolean emailVerificado,
            String nome) {
        return cadastrar(googleSubject, email, emailVerificado, nome, null);
    }

    @Transactional
    public Usuario cadastrar(
            String googleSubject,
            String email,
            Boolean emailVerificado,
            String nome,
            String fotoGoogleUrl) {

        IdentidadeGoogle identidade = validarIdentidadeGoogle(
                googleSubject, email, emailVerificado);

        Usuario vinculado = usuarioRepository
                .findByGoogleSubject(identidade.subject())
                .orElse(null);

        if (vinculado != null) {
            validarContaAtiva(vinculado);
            validarAcessoInstitucional(vinculado);
            atualizarFotoGoogle(vinculado, fotoGoogleUrl);
            return vinculado;
        }

        Usuario existente = usuarioRepository
                .findByEmailIgnoreCase(identidade.email())
                .orElse(null);

        if (existente != null) {
            validarContaAtiva(existente);
            throw falha("google_email_ja_cadastrado",
                    "Este e-mail já pertence a uma conta da biblioteca.");
        }

        Usuario novoUsuario = new Usuario();
        novoUsuario.setNomeUsuario(gerarNomeUnico(nome, identidade.email()));
        novoUsuario.setEmail(identidade.email());
        novoUsuario.setSenha(codificadorSenha.encode(UUID.randomUUID().toString()));
        novoUsuario.setTelefone(null);
        novoUsuario.setGoogleSubject(identidade.subject());
        novoUsuario.setFotoGoogleUrl(normalizarFotoGoogle(fotoGoogleUrl));
        novoUsuario.setPerfil(PerfilUsuario.LEITOR);
        novoUsuario.setAtivo(true);

        Usuario usuarioSalvo = usuarioRepository.save(novoUsuario);
        servicoVinculo.garantirVinculoAtual(usuarioSalvo);
        return usuarioSalvo;
    }

    /** Vincula uma identidade Google à conta local de mesmo e-mail. */
    @Transactional
    public Usuario vincular(
            Long usuarioId,
            String googleSubject,
            String email,
            Boolean emailVerificado) {
        return vincular(usuarioId, googleSubject, email, emailVerificado, null);
    }

    @Transactional
    public Usuario vincular(
            Long usuarioId,
            String googleSubject,
            String email,
            Boolean emailVerificado,
            String fotoGoogleUrl) {

        if (usuarioId == null) {
            throw falha("usuario_local_ausente",
                    "Não foi possível identificar a conta local.");
        }

        IdentidadeGoogle identidade = validarIdentidadeGoogle(
                googleSubject, email, emailVerificado);

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> falha(
                        "usuario_local_ausente",
                        "A conta local não foi encontrada."));

        validarContaAtiva(usuario);
        validarAcessoInstitucional(usuario);

        if (!usuario.getEmail().equalsIgnoreCase(identidade.email())) {
            throw falha("google_email_diferente",
                    "Use no Google o mesmo e-mail cadastrado na biblioteca.");
        }

        Usuario donoDoGoogleSubject = usuarioRepository
                .findByGoogleSubject(identidade.subject())
                .orElse(null);

        if (donoDoGoogleSubject != null
                && !donoDoGoogleSubject.getId().equals(usuario.getId())) {
            throw falha("google_conta_ja_vinculada",
                    "Esta conta do Google já está vinculada a outro usuário.");
        }

        if (usuario.getGoogleSubject() != null
                && !usuario.getGoogleSubject().isBlank()
                && !usuario.getGoogleSubject().equals(identidade.subject())) {
            throw falha("usuario_ja_vinculado",
                    "A conta local já está vinculada a outro usuário do Google.");
        }

        usuario.setGoogleSubject(identidade.subject());
        usuario.setFotoGoogleUrl(normalizarFotoGoogle(fotoGoogleUrl));
        return usuarioRepository.save(usuario);
    }

    private void atualizarFotoGoogle(Usuario usuario, String fotoGoogleUrl) {
        String fotoNormalizada = normalizarFotoGoogle(fotoGoogleUrl);
        if (fotoNormalizada != null) {
            usuario.setFotoGoogleUrl(fotoNormalizada);
        }
    }

    private String normalizarFotoGoogle(String fotoGoogleUrl) {
        if (fotoGoogleUrl == null || fotoGoogleUrl.isBlank()) {
            return null;
        }
        String normalizada = fotoGoogleUrl.trim();
        if (normalizada.length() > 2048
                || !normalizada.regionMatches(true, 0, "https://", 0, 8)) {
            return null;
        }
        return normalizada;
    }

    private IdentidadeGoogle validarIdentidadeGoogle(
            String googleSubject,
            String email,
            Boolean emailVerificado) {

        if (googleSubject == null || googleSubject.isBlank()) {
            throw falha("google_subject_ausente",
                    "O Google não informou um identificador de conta válido.");
        }

        if (!Boolean.TRUE.equals(emailVerificado)) {
            throw falha("google_email_nao_verificado",
                    "A conta do Google precisa ter um e-mail verificado.");
        }

        if (email == null || email.isBlank()) {
            throw falha("google_email_ausente",
                    "O Google não informou um e-mail para esta conta.");
        }

        String emailNormalizado = RegrasUsuario.normalizarEmail(email);
        if (!RegrasUsuario.emailValido(emailNormalizado)) {
            throw falha("google_email_invalido",
                    "O Google informou um e-mail inválido para esta conta.");
        }

        return new IdentidadeGoogle(
                googleSubject.trim(),
                emailNormalizado);
    }

    private void validarContaAtiva(Usuario usuario) {
        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw falha("usuario_desativado",
                    "Esta conta está desativada. Procure a biblioteca.");
        }
    }

    private void validarAcessoInstitucional(Usuario usuario) {
        try {
            servicoVinculo.obterVinculoAtual(usuario);
        } catch (ExcecaoAcessoBiblioteca excecao) {
            throw falha("biblioteca_acesso_negado", excecao.getMessage());
        }
    }

    private String gerarNomeUnico(String nome, String email) {
        // Sufixos numéricos preservam um nome legível quando já existe homônimo.
        String nomeBase = RegrasUsuario.sanitizarNomeExterno(nome);

        if (nomeBase == null) {
            nomeBase = "";
        }

        if (nomeBase.isBlank()) {
            int separador = email.indexOf('@');
            nomeBase = separador > 0 ? email.substring(0, separador) : email;
        }

        if (nomeBase.isBlank()) {
            nomeBase = "Leitor";
        }

        nomeBase = RegrasUsuario.limitar(
                nomeBase, RegrasUsuario.NOME_MAXIMO);

        if (!usuarioRepository.existsByNomeUsuarioIgnoreCase(nomeBase)) {
            return nomeBase;
        }

        int sufixo = 2;

        while (true) {
            String complemento = " (" + sufixo + ")";
            String candidato = RegrasUsuario.limitar(
                    nomeBase,
                    RegrasUsuario.NOME_MAXIMO - complemento.length()) + complemento;

            if (!usuarioRepository.existsByNomeUsuarioIgnoreCase(candidato)) {
                return candidato;
            }

            sufixo++;
        }
    }

    private OAuth2AuthenticationException falha(String codigo, String mensagem) {
        return new OAuth2AuthenticationException(
                new OAuth2Error(codigo),
                mensagem);
    }

    private record IdentidadeGoogle(String subject, String email) {
    }
}

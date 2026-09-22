package com.library.demo.usuario.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.usuario.dto.CadastroUsuarioDTO;
import com.library.demo.usuario.dto.UsuarioRespostaDTO;
import com.library.demo.usuario.model.PerfilUsuario;
import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.repository.UsuarioRepository;

@Service
public class UsuarioService {

        private final UsuarioRepository usuarioRepository;
        private final PasswordEncoder passwordEncoder;

        public UsuarioService(
                        UsuarioRepository usuarioRepository,
                        PasswordEncoder passwordEncoder) {
                this.usuarioRepository = usuarioRepository;
                this.passwordEncoder = passwordEncoder;
        }

        @Transactional
        public UsuarioRespostaDTO cadastrar(
                        CadastroUsuarioDTO dados) {
                validarDados(dados);

                String emailNormalizado = dados.getEmail()
                                .trim()
                                .toLowerCase(Locale.ROOT);

                String nomeNormalizado = dados.getNomeUsuario().trim();

                if (usuarioRepository
                                .existsByEmailIgnoreCase(emailNormalizado)) {
                        throw new IllegalArgumentException(
                                        "Já existe uma conta cadastrada com este e-mail.");
                }

                if (usuarioRepository
                                .existsByNomeUsuarioIgnoreCase(nomeNormalizado)) {
                        throw new IllegalArgumentException(
                                        "Este nome de usuário já está em uso.");
                }

                Usuario usuario = new Usuario();

                usuario.setNomeUsuario(nomeNormalizado);
                usuario.setEmail(emailNormalizado);

                usuario.setSenha(
                                passwordEncoder.encode(dados.getSenha()));

                usuario.setTelefone(
                                normalizarTelefone(dados.getTelefone()));

                usuario.setPerfil(PerfilUsuario.LEITOR);
                usuario.setAtivo(true);

                Usuario salvo = usuarioRepository.save(usuario);

                return converterParaResposta(salvo);
        }

        @Transactional(readOnly = true)
        public UsuarioRespostaDTO buscarPerfil(Usuario usuarioAutenticado) {
                return converterParaResposta(usuarioAutenticado);
        }

        private void validarDados(
                        CadastroUsuarioDTO dados) {
                if (dados == null) {
                        throw new IllegalArgumentException(
                                        "Os dados do cadastro são obrigatórios.");
                }

                if (dados.getNomeUsuario() == null ||
                                dados.getNomeUsuario().isBlank()) {
                        throw new IllegalArgumentException(
                                        "O nome de usuário é obrigatório.");
                }

                if (dados.getEmail() == null ||
                                dados.getEmail().isBlank()) {
                        throw new IllegalArgumentException(
                                        "O e-mail é obrigatório.");
                }

                if (dados.getSenha() == null ||
                                dados.getSenha().isBlank()) {
                        throw new IllegalArgumentException(
                                        "A senha é obrigatória.");
                }

                if (dados.getSenha().length() < 8) {
                        throw new IllegalArgumentException(
                                        "A senha deve possuir pelo menos 8 caracteres.");
                }
        }

        private String normalizarTelefone(String telefone) {
                if (telefone == null || telefone.isBlank()) {
                        return null;
                }

                return telefone.replaceAll("\\D", "");
        }

        private UsuarioRespostaDTO converterParaResposta(
                        Usuario usuario) {
                return new UsuarioRespostaDTO(
                                usuario.getId(),
                                usuario.getNomeUsuario(),
                                usuario.getEmail(),
                                usuario.getTelefone(),
                                usuario.getPerfil().name(),
                                usuario.getAtivo(),
                                usuario.getCriadoEm());
        }
}
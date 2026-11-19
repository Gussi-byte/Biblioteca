package com.library.demo.usuario.aplicacao;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.usuario.dominio.PreferenciaPortalUsuario;
import com.library.demo.usuario.dominio.TemaPortal;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.PreferenciaPortalUsuarioRepository;
import com.library.demo.usuario.persistencia.UsuarioRepository;

@Service
public class PreferenciaTemaPortalService {
    private final PreferenciaPortalUsuarioRepository preferencias;
    private final UsuarioRepository usuarios;

    public PreferenciaTemaPortalService(PreferenciaPortalUsuarioRepository preferencias, UsuarioRepository usuarios) {
        this.preferencias = preferencias;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public String consultar(Usuario conta) {
        validarConta(conta);
        return preferencias.findById(conta.getId()).map(preferencia -> preferencia.getTema().valor()).orElse(null);
    }

    /** A identidade vem da sessão; o cabeçalho apenas detecta uma aba de outra conta. */
    @Transactional
    public String salvar(Usuario conta, Long contaEsperada, String valor) {
        validarConta(conta);
        if (!conta.getId().equals(contaEsperada)) {
            throw new AccessDeniedException("A conta da página mudou. Atualize a página.");
        }
        TemaPortal tema = TemaPortal.de(valor);
        // Serializa inclusive a primeira criação, sem alterar a entidade de usuário.
        Usuario atual = usuarios.findByIdForUpdate(conta.getId())
                .orElseThrow(() -> new AccessDeniedException("Conta indisponível."));
        validarConta(atual);
        var preferencia = preferencias.findById(atual.getId())
                .orElseGet(() -> new PreferenciaPortalUsuario(atual.getId(), tema));
        preferencia.setTema(tema);
        preferencias.save(preferencia);
        return tema.valor();
    }

    private void validarConta(Usuario conta) {
        if (conta == null || conta.getId() == null || !Boolean.TRUE.equals(conta.getAtivo())) {
            throw new AccessDeniedException("Conta indisponível.");
        }
    }
}

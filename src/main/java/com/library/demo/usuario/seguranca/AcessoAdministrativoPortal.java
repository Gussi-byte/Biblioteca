package com.library.demo.usuario.seguranca;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.library.demo.usuario.dominio.Usuario;

import jakarta.servlet.http.HttpServletRequest;

/** Autorização global explícita, independente de cargos institucionais. */
@Component
public class AcessoAdministrativoPortal {
    private static final Logger LOGGER = LoggerFactory.getLogger(AcessoAdministrativoPortal.class);
    private final FachadaUsuarioAutenticado contas;
    private final Set<Long> administradores;

    public AcessoAdministrativoPortal(FachadaUsuarioAutenticado contas,
            @Value("${biblioteca.portal.administradores:}") String ids) {
        this.contas = contas;
        administradores = Arrays.stream(ids.split(","))
                .map(valor -> valor.trim()).filter(valor -> !valor.isEmpty())
                .map(valor -> Long.valueOf(valor)).peek(id -> {
                    if (id <= 0) {
                        throw new IllegalArgumentException("IDs de administradores do portal devem ser positivos.");
                    }
                }).collect(Collectors.toUnmodifiableSet());
        LOGGER.info("PORTAL_ADMIN_CONFIG quantidade_ids_autorizados={}", administradores.size());
    }

    public boolean permitido(Authentication autenticacao) {
        return !administradores.isEmpty()
                && contas.localizar(autenticacao).map(conta -> permitido(conta)).orElse(false);
    }

    public boolean permitido(Authentication autenticacao, HttpServletRequest requisicao) {
        return !administradores.isEmpty()
                && contas.localizar(autenticacao, requisicao).map(conta -> permitido(conta)).orElse(false);
    }

    public boolean permitido(Usuario conta) {
        return conta != null && conta.getId() != null && Boolean.TRUE.equals(conta.getAtivo())
                && administradores.contains(conta.getId());
    }

    public void exigir(Authentication autenticacao) {
        if (!permitido(autenticacao)) {
            throw new AccessDeniedException("A administração do portal exige autorização global.");
        }
    }
}

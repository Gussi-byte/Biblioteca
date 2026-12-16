package com.library.demo.configuracao;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.Nullable;
import org.springframework.core.io.Resource;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.resource.AbstractResourceResolver;
import org.springframework.web.servlet.resource.ResourceResolverChain;

/** Revalida a autorização antes de servir bytes, HEAD ou respostas condicionais. */
final class ResolutorUploadProtegido extends AbstractResourceResolver {
    private final AcessoUpload acesso;
    private final Path diretorio;

    ResolutorUploadProtegido(AcessoUpload acesso, Path diretorio) {
        this.acesso = acesso; this.diretorio = diretorio;
    }

    @Override
    protected @Nullable Resource resolveResourceInternal(@Nullable HttpServletRequest requisicao,
            String caminho, List<? extends Resource> locais, ResourceResolverChain cadeia) {
        if (requisicao == null || !acesso.permitido(caminho,
                SecurityContextHolder.getContext().getAuthentication())) return null;
        Resource recurso = cadeia.resolveResource(requisicao, caminho, locais);
        if (recurso == null) return null;
        try {
            if (recurso.isFile()) {
                Path arquivo = recurso.getFile().toPath().toAbsolutePath().normalize();
                // O fallback classpath não está no diretório externo.
                if (arquivo.startsWith(diretorio) &&
                        (!arquivo.toRealPath().startsWith(diretorio.toRealPath()) || temLink(arquivo))) return null;
            }
            return recurso;
        } catch (IOException e) {
            return null;
        }
    }

    private boolean temLink(Path arquivo) {
        for (Path atual = arquivo; atual != null && atual.startsWith(diretorio); atual = atual.getParent()) {
            if (Files.isSymbolicLink(atual)) return true;
        }
        return false;
    }

    @Override
    protected @Nullable String resolveUrlPathInternal(String caminho, List<? extends Resource> locais,
            ResourceResolverChain cadeia) {
        // URLs de upload não passam por versionamento nem cache compartilhado.
        return null;
    }
}

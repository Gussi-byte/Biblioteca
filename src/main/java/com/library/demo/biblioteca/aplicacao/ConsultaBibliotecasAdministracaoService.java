package com.library.demo.biblioteca.aplicacao;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.dto.BibliotecasAdministracaoResponse;
import com.library.demo.biblioteca.aplicacao.dto.BibliotecasAdministracaoResponse.Item;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;
import com.library.demo.biblioteca.persistencia.BibliotecaRepository;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;

/** Consulta global de bibliotecas, independente do contexto institucional selecionado. */
@Service
public class ConsultaBibliotecasAdministracaoService {
    private static final int TAMANHO_MAXIMO = 24;
    private static final int DESLOCAMENTO_MAXIMO = 100_000;
    private final BibliotecaRepository bibliotecas;
    private final AcessoAdministrativoPortal acesso;

    public ConsultaBibliotecasAdministracaoService(BibliotecaRepository bibliotecas,
            AcessoAdministrativoPortal acesso) {
        this.bibliotecas = bibliotecas;
        this.acesso = acesso;
    }

    @Transactional(readOnly = true)
    public BibliotecasAdministracaoResponse consultar(Authentication autenticacao,
            int pagina, int tamanho, VisibilidadeBiblioteca visibilidade, Boolean ativa) {
        acesso.exigir(autenticacao);
        if (pagina < 0 || tamanho < 1 || tamanho > TAMANHO_MAXIMO
                || (long) pagina * tamanho > DESLOCAMENTO_MAXIMO) {
            throw new IllegalArgumentException("A página deve ser válida e conter entre 1 e 24 bibliotecas.");
        }
        var ordem = Sort.by("nome").ascending().and(Sort.by("id").ascending());
        var resultado = bibliotecas.consultarAdministracao(visibilidade, ativa,
                PageRequest.of(pagina, tamanho, ordem));
        var itens = resultado.getContent().stream().map(b -> new Item(b.getId(), b.getNome(),
                b.getSlug(), b.getVisibilidade(), Boolean.TRUE.equals(b.getAtiva()),
                b.getCidade(), b.getPais(), b.getCriadoEm())).toList();
        return new BibliotecasAdministracaoResponse(itens, pagina, tamanho,
                resultado.getTotalElements(), Math.max(1, resultado.getTotalPages()));
    }
}

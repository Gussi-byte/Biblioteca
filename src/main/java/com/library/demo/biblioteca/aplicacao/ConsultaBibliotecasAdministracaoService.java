package com.library.demo.biblioteca.aplicacao;

import static org.springframework.data.core.TypedPropertyPath.path;

import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.data.core.TypedPropertyPath;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.dto.BibliotecasAdministracaoResponse;
import com.library.demo.biblioteca.aplicacao.dto.BibliotecasAdministracaoResponse.Item;
import com.library.demo.biblioteca.aplicacao.dto.BibliotecasAdministracaoResponse.Resumo;
import com.library.demo.biblioteca.aplicacao.dto.OrdenacaoBibliotecas;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;
import com.library.demo.biblioteca.persistencia.BibliotecaRepository;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;

/** Consulta global de bibliotecas, independente do contexto institucional selecionado. */
@Service
public class ConsultaBibliotecasAdministracaoService {
    // Getters em lambdas preservam compatibilidade com a análise de nulidade do editor.
    private static final TypedPropertyPath<Biblioteca, String> NOME =
            path((Biblioteca biblioteca) -> biblioteca.getNome());
    private static final TypedPropertyPath<Biblioteca, LocalDateTime> ATUALIZADO_EM =
            path((Biblioteca biblioteca) -> biblioteca.getAtualizadoEm());
    private static final TypedPropertyPath<Biblioteca, Long> ID =
            path((Biblioteca biblioteca) -> biblioteca.getId());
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
            int pagina, int tamanho, VisibilidadeBiblioteca visibilidade, Boolean ativa,
            String busca, OrdenacaoBibliotecas ordenacao) {
        acesso.exigir(autenticacao);
        if (pagina < 0 || tamanho < 1 || tamanho > TAMANHO_MAXIMO
                || (long) pagina * tamanho > DESLOCAMENTO_MAXIMO) {
            throw new IllegalArgumentException("A página deve ser válida e conter entre 1 e 24 bibliotecas.");
        }
        String termo = busca == null ? "" : busca.strip();
        if (termo.length() > 120 || ordenacao == null) {
            throw new IllegalArgumentException("A busca deve ter até 120 caracteres e a ordenação deve ser válida.");
        }
        String padrao = "%" + termo.toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        Sort ordem = switch (ordenacao) {
            case NOME_ASC -> Sort.by(NOME).ascending();
            case NOME_DESC -> Sort.by(NOME).descending();
            case RECENTES -> Sort.by(ATUALIZADO_EM).descending();
        };
        ordem = ordem.and(Sort.by(ID).ascending());
        var resultado = bibliotecas.consultarAdministracao(visibilidade, ativa, padrao,
                PageRequest.of(pagina, tamanho, ordem));
        var itens = resultado.getContent().stream().map(b -> new Item(b.getId(), b.getNome(),
                b.getSlug(), b.getVisibilidade(), Boolean.TRUE.equals(b.getAtiva()),
                b.getCidade(), b.getPais(), b.getCriadoEm(), b.getAtualizadoEm(), b.getDescricao(),
                b.getLocalizacao(), b.getNomeProprietario(), b.getClassificacao())).toList();
        var totais = bibliotecas.resumirAdministracao(VisibilidadeBiblioteca.PUBLICA);
        var resumo = new Resumo(totais.getTotal(), totais.getPublicas(),
                totais.getTotal() - totais.getPublicas(), totais.getAtivas(),
                totais.getTotal() - totais.getAtivas());
        return new BibliotecasAdministracaoResponse(itens, pagina, tamanho,
                resultado.getTotalElements(), Math.max(1, resultado.getTotalPages()), resumo);
    }
}

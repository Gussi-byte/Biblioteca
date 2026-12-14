package com.library.demo.acervo.aplicacao;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.ConsultaCatalogo;
import com.library.demo.acervo.persistencia.ConsultaCatalogoRepository;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;

/** Consulta administrativa com recorte no banco e coleções prontas para a view. */
@Service
public class ConsultaRepositorioService {
    private final ConsultaCatalogoRepository catalogo;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public ConsultaRepositorioService(ConsultaCatalogoRepository catalogo, ServicoBibliotecaAtual bibliotecaAtual) {
        this.catalogo = catalogo;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    @Transactional(readOnly = true)
    public Page<Obra> consultar(int pagina, int tamanho, String termo, String campo) {
        if (campo == null) throw new IllegalArgumentException("Campo de busca inválido.");
        String busca = switch (campo) {
            case "titulo" -> "titulo";
            case "autores" -> "autor";
            case "data" -> "ano";
            case "tag" -> "assunto";
            default -> throw new IllegalArgumentException("Campo de busca inválido.");
        };
        var filtro = new ConsultaCatalogo(pagina, tamanho, termo, busca,
                List.of(), List.of(), List.of(), "titulo");
        var resultado = catalogo.consultar(bibliotecaAtual.obter().getId(), filtro);
        resultado.forEach(obra -> {
            obra.getAutores().size();
            obra.getCategorias().size();
        });
        return resultado;
    }
}

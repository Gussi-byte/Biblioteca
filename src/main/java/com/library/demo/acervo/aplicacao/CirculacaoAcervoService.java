package com.library.demo.acervo.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.dominio.StatusExemplar;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;

/** Resolve e bloqueia os vínculos físicos usados pela circulação. */
@Service
public class CirculacaoAcervoService {

    private final RegistroAcervoRepository registros;
    private final ExemplarRepository exemplares;

    public CirculacaoAcervoService(
            RegistroAcervoRepository registros,
            ExemplarRepository exemplares) {
        this.registros = registros;
        this.exemplares = exemplares;
    }

    public ContextoCirculacao bloquearPorObra(Obra obra) {
        if (obra == null || obra.getId() == null || obra.getBiblioteca() == null
                || obra.getBiblioteca().getId() == null) {
            throw new IllegalArgumentException(
                    "A obra precisa pertencer a uma biblioteca antes da circulação.");
        }

        Long bibliotecaId = obra.getBiblioteca().getId();
        RegistroAcervo registro = registros
                .bloquearPorObraLegadaEBiblioteca(obra.getId(), bibliotecaId)
                .orElseThrow(() -> new IllegalStateException(
                        "A obra não possui registro de acervo compatível."));
        List<Exemplar> copias = exemplares.bloquearPorRegistroEBiblioteca(
                registro.getId(), bibliotecaId);
        if (copias.isEmpty()) {
            throw new IllegalStateException(
                    "O registro de acervo não possui exemplar para circulação.");
        }

        StatusExemplar statusEsperado = obra.getStatus() == StatusObra.RESERVADO
                ? StatusExemplar.RESERVADO
                : StatusExemplar.DISPONIVEL;

        Exemplar exemplar = copias.stream()
                .filter(copia -> copia.getStatus() == statusEsperado)
                .findFirst()
                .orElseThrow(() -> new ExcecaoConflitoNegocio(
                        "Não há exemplar "
                                + descricao(statusEsperado)
                                + " para esta operação. Atualize a página e tente novamente."));

        return new ContextoCirculacao(registro, exemplar);
    }

    private String descricao(StatusExemplar status) {
        return status == StatusExemplar.RESERVADO ? "reservado" : "disponível";
    }

    public Exemplar bloquearExemplar(Exemplar exemplar, Long bibliotecaId) {
        if (exemplar == null || exemplar.getId() == null || bibliotecaId == null) {
            throw new IllegalStateException(
                    "O vínculo do exemplar da circulação está incompleto.");
        }
        return exemplares.bloquearPorIdEBiblioteca(exemplar.getId(), bibliotecaId)
                .orElseThrow(() -> new IllegalStateException(
                        "O exemplar da circulação não pertence à biblioteca."));
    }

    public void salvar(Exemplar exemplar) {
        exemplares.save(exemplar);
    }

    public record ContextoCirculacao(
            RegistroAcervo registro,
            Exemplar exemplar) {
    }
}

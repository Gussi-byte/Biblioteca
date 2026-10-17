package com.library.demo.acervo.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.library.demo.acervo.model.Edicao;
import com.library.demo.acervo.model.Exemplar;
import com.library.demo.acervo.model.Obra;
import com.library.demo.acervo.model.ObraBibliografica;
import com.library.demo.acervo.model.RegistroAcervo;
import com.library.demo.acervo.repository.EdicaoRepository;
import com.library.demo.acervo.repository.ExemplarRepository;
import com.library.demo.acervo.repository.ObraBibliograficaRepository;
import com.library.demo.acervo.repository.RegistroAcervoRepository;

/**
 * Mantém o formulário legado sincronizado com o catálogo compartilhado e com
 * o registro institucional enquanto os fluxos próprios ainda são introduzidos.
 */
@Service
public class EstruturaAcervoService {

    private final ObraBibliograficaRepository obrasBibliograficas;
    private final EdicaoRepository edicoes;
    private final RegistroAcervoRepository registros;
    private final ExemplarRepository exemplares;

    public EstruturaAcervoService(
            ObraBibliograficaRepository obrasBibliograficas,
            EdicaoRepository edicoes,
            RegistroAcervoRepository registros,
            ExemplarRepository exemplares) {
        this.obrasBibliograficas = obrasBibliograficas;
        this.edicoes = edicoes;
        this.registros = registros;
        this.exemplares = exemplares;
    }

    public void criarPara(Obra obra) {
        ObraBibliografica obraBibliografica = obrasBibliograficas.save(
                ObraBibliografica.aPartirDe(obra));
        Edicao edicao = edicoes.save(Edicao.aPartirDe(obraBibliografica, obra));
        RegistroAcervo registro = registros.save(RegistroAcervo.vincular(obra, edicao));
        exemplares.save(Exemplar.inicialDe(
                registro,
                gerarCodigoTombo(obra),
                obra.getStatus()));
    }

    public void sincronizarCom(Obra obra) {
        Optional<RegistroAcervo> registroExistente = obterRegistro(obra);
        if (registroExistente.isEmpty()) {
            criarPara(obra);
            return;
        }

        RegistroAcervo registro = registroExistente.get();
        ObraBibliografica obraBibliografica = registro
                .getEdicao()
                .getObraBibliografica();
        obraBibliografica.sincronizarCom(obra);
        obrasBibliograficas.save(obraBibliografica);

        Edicao edicao = registro.getEdicao();
        edicao.sincronizarMetadados(obra);
        edicoes.save(edicao);

        registro.sincronizarDadosLocais(obra);
        registros.save(registro);
        sincronizarExemplarInicial(obra, registro);
    }

    /** Atualiza somente a disponibilidade mantida durante a transição. */
    public void sincronizarStatusCom(Obra obra) {
        Optional<RegistroAcervo> registro = obterRegistro(obra);
        if (registro.isEmpty()) {
            criarPara(obra);
            return;
        }
        sincronizarExemplarInicial(obra, registro.get());
    }

    private Optional<RegistroAcervo> obterRegistro(Obra obra) {
        return registros.findByObraLegadaIdAndBibliotecaId(
                obra.getId(),
                obra.getBiblioteca().getId());
    }

    private void sincronizarExemplarInicial(Obra obra, RegistroAcervo registro) {
        Long bibliotecaId = obra.getBiblioteca().getId();
        Exemplar exemplar = registro.getId() == null
                ? null
                : exemplares
                        .findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
                                registro.getId(),
                                bibliotecaId)
                        .orElse(null);

        if (exemplar == null) {
            exemplares.save(Exemplar.inicialDe(
                    registro,
                    gerarCodigoTombo(obra),
                    obra.getStatus()));
            return;
        }

        exemplar.sincronizarStatusLegado(obra.getStatus());
        exemplares.save(exemplar);
    }

    private String gerarCodigoTombo(Obra obra) {
        return obra.getId() == null
                ? "AUTO-" + UUID.randomUUID()
                : "LEGADO-" + obra.getId();
    }
}

package com.library.demo.acervo.aplicacao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.acervo.web.dto.edicao.EdicaoCriadaResponse;
import com.library.demo.acervo.web.dto.edicao.NovaEdicaoRequest;
import com.library.demo.acervo.web.dto.registro.NovoRegistroRequest;
import com.library.demo.acervo.web.dto.registro.RegistroCriadoResponse;
import com.library.demo.biblioteca.model.Biblioteca;
import com.library.demo.biblioteca.servico.ServicoBibliotecaAtual;
import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.catalogo.persistencia.EdicaoRepository;
import com.library.demo.catalogo.persistencia.ObraBibliograficaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/** Cadastra edicoes e seus vinculos com a biblioteca ativa. */
@Service
public class CadastroAcervoService {

    private final ObraBibliograficaRepository obrasBibliograficas;
    private final EdicaoRepository edicoes;
    private final RegistroAcervoRepository registros;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public CadastroAcervoService(
            ObraBibliograficaRepository obrasBibliograficas,
            EdicaoRepository edicoes,
            RegistroAcervoRepository registros,
            ServicoBibliotecaAtual bibliotecaAtual) {
        this.obrasBibliograficas = obrasBibliograficas;
        this.edicoes = edicoes;
        this.registros = registros;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    /** Cria uma edicao compartilhada e a registra na biblioteca ativa. */
    @Transactional
    public EdicaoCriadaResponse cadastrarEdicao(
            Long obraBibliograficaId,
            NovaEdicaoRequest dados) {
        ValidacaoAcervo.validarId(
                obraBibliograficaId,
                "A obra bibliográfica é obrigatória.");
        validarEdicao(dados);

        ObraBibliografica obra = obrasBibliograficas.findById(obraBibliograficaId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Obra bibliográfica não encontrada."));
        Biblioteca biblioteca = bibliotecaAtual.obter();

        Edicao edicao = edicoes.save(Edicao.nova(
                obra,
                dados.anoPublicacao(),
                dados.editora(),
                dados.isbn(),
                dados.numeroEdicao(),
                dados.volume(),
                dados.idioma(),
                dados.quantidadePaginas()));
        RegistroAcervo registro = registros.save(RegistroAcervo.registrar(
                biblioteca,
                edicao,
                dados.codigoCdu()));

        return new EdicaoCriadaResponse(
                obra.getId(),
                edicao.getId(),
                registro.getId());
    }

    /** Vincula uma edicao existente ao acervo da biblioteca ativa. */
    @Transactional
    public RegistroCriadoResponse registrarEdicaoExistente(
            Long edicaoId,
            NovoRegistroRequest dados) {
        ValidacaoAcervo.validarId(edicaoId, "A edição é obrigatória.");
        if (dados == null) {
            throw new IllegalArgumentException(
                    "Os dados do registro são obrigatórios.");
        }

        Biblioteca biblioteca = bibliotecaAtual.obter();
        Edicao edicao = edicoes.findById(edicaoId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Edição não encontrada."));
        if (registros.existsByEdicaoIdAndBibliotecaId(
                edicaoId,
                biblioteca.getId())) {
            throw new ExcecaoConflitoNegocio(
                    "Esta edição já pertence ao acervo da biblioteca ativa.");
        }

        RegistroAcervo registro = registros.save(RegistroAcervo.registrar(
                biblioteca,
                edicao,
                dados.codigoCdu()));
        return new RegistroCriadoResponse(edicaoId, registro.getId());
    }

    private void validarEdicao(NovaEdicaoRequest dados) {
        if (dados == null) {
            throw new IllegalArgumentException(
                    "Os dados da edição são obrigatórios.");
        }
        if (dados.anoPublicacao() != null
                && (dados.anoPublicacao() < 0
                        || dados.anoPublicacao() > 9999)) {
            throw new IllegalArgumentException(
                    "O ano de publicação é inválido.");
        }
        if (dados.quantidadePaginas() != null
                && dados.quantidadePaginas() <= 0) {
            throw new IllegalArgumentException(
                    "A quantidade de páginas deve ser positiva.");
        }
    }
}

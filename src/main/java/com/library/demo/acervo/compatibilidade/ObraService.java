package com.library.demo.acervo.compatibilidade;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.acervo.capa.ArmazenamentoCapaService;
import com.library.demo.acervo.persistencia.ObraRepository;
import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.catalogo.dominio.Autor;
import com.library.demo.catalogo.dominio.Categoria;
import com.library.demo.catalogo.persistencia.AutorRepository;
import com.library.demo.catalogo.persistencia.CategoriaRepository;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/**
 * Coordena o cadastro administrativo de obras, seus relacionamentos e capas.
 * Também sincroniza arquivos com o resultado da transação: capas novas são
 * removidas em rollback e capas substituídas somente depois do commit.
 */
@Service
public class ObraService {

    private final ObraRepository obraRepository;
    private final AutorRepository autorRepository;
    private final CategoriaRepository categoriaRepository;
    private final EmprestimoRepository emprestimoRepository;
    private final ReservaRepository reservaRepository;
    private final ServicoBibliotecaAtual bibliotecaAtual;
    private final SincronizadorAcervoLegado estruturaAcervo;
    private final ArmazenamentoCapaService armazenamentoCapa;

    public ObraService(ObraRepository obraRepository,
            AutorRepository autorRepository,
            CategoriaRepository categoriaRepository,
            EmprestimoRepository emprestimoRepository,
            ReservaRepository reservaRepository,
            ArmazenamentoCapaService armazenamentoCapa,
            ServicoBibliotecaAtual bibliotecaAtual,
            SincronizadorAcervoLegado estruturaAcervo) {
        this.obraRepository = obraRepository;
        this.autorRepository = autorRepository;
        this.categoriaRepository = categoriaRepository;
        this.emprestimoRepository = emprestimoRepository;
        this.reservaRepository = reservaRepository;
        this.armazenamentoCapa = armazenamentoCapa;
        this.bibliotecaAtual = bibliotecaAtual;
        this.estruturaAcervo = estruturaAcervo;
    }

    /** Resolve autores/categorias, armazena a capa opcional e persiste a obra. */
    @Transactional
    public Obra salvarComRelacionamentos(Obra obra, String autorNomes, String categoriasNomes,
            MultipartFile arquivoCapa) {
        return salvarComRelacionamentos(
                obra,
                autorNomes,
                categoriasNomes,
                arquivoCapa,
                null);
    }

    /**
     * Cadastra o item no acervo mantendo a entidade legada como ponte para as
     * telas que ainda não operam diretamente sobre edição e exemplar.
     */
    @Transactional
    public Obra salvarComRelacionamentos(
            Obra obra,
            String autorNomes,
            String categoriasNomes,
            MultipartFile arquivoCapa,
            ItemAcervoCriacaoRequest itemAcervo) {
        if (obra.getId() != null) {
            throw new IllegalArgumentException("O cadastro exige uma nova obra, sem ID existente.");
        }
        ItemAcervoCriacaoRequest dados = itemAcervo == null
                ? ItemAcervoCriacaoRequest.compatibilidadeLegada()
                : itemAcervo;
        obra.associarBiblioteca(bibliotecaAtual.obter());
        if (dados.obraBibliograficaId() == null) {
            aplicarRelacionamentos(obra, autorNomes, categoriasNomes);
        } else {
            estruturaAcervo.prepararObraLegada(obra, dados);
        }

        if (arquivoCapa != null && !arquivoCapa.isEmpty()) {
            if (dados.edicaoCatalogoId() != null) {
                throw new IllegalArgumentException(
                        "A capa de uma edição existente não pode ser alterada neste cadastro.");
            }
            obra.setNomeArquivoCapa(armazenamentoCapa.salvar(arquivoCapa));
        }

        Obra obraSalva = obraRepository.save(obra);
        if (itemAcervo == null) {
            estruturaAcervo.criarPara(obraSalva);
        } else {
            estruturaAcervo.criarPara(obraSalva, dados);
        }
        return obraSalva;
    }

    /**
     * Atualiza dados de uma obra existente, incluindo seus relacionamentos e
     * arquivo de capa.
     */
    @Transactional
    public Obra atualizarComRelacionamentos(Long id, Obra dadosAtualizados, String autorNomes, String categoriasNomes,
            MultipartFile arquivoCapa) {
        return atualizarComRelacionamentos(
                id,
                dadosAtualizados,
                autorNomes,
                categoriasNomes,
                arquivoCapa,
                null);
    }

    @Transactional
    public Obra atualizarComRelacionamentos(
            Long id,
            Obra dadosAtualizados,
            String autorNomes,
            String categoriasNomes,
            MultipartFile arquivoCapa,
            ItemAcervoCriacaoRequest itemAcervo) {

        // Validação de existência da obra
        Obra obraExistente = obraRepository.findByIdAndBibliotecaId(
                id,
                bibliotecaAtual.obter().getId())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado("Obra não encontrada com ID: " + id));

        copiarDadosEditaveis(dadosAtualizados, obraExistente);
        aplicarRelacionamentos(obraExistente, autorNomes, categoriasNomes);

        // Atualização do arquivo de capa
        if (arquivoCapa != null && !arquivoCapa.isEmpty()) {
            String capaAnterior = obraExistente.getNomeArquivoCapa();
            obraExistente.setNomeArquivoCapa(armazenamentoCapa.salvar(arquivoCapa));
            armazenamentoCapa.removerDepoisDoCommit(capaAnterior);
        }

        Obra obraSalva = obraRepository.save(obraExistente);
        estruturaAcervo.sincronizarCom(obraSalva);
        estruturaAcervo.atualizarExemplarInicial(obraSalva, itemAcervo);
        return obraSalva;
    }

    /**
     * Remove uma obra pelo ID.
     */
    @Transactional
    public void deletar(Long id) {
        Obra obra = obraRepository.findByIdAndBibliotecaIdForUpdate(
                id,
                bibliotecaAtual.obter().getId())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado("Obra não encontrada para exclusão."));

        boolean possuiEmprestimos = emprestimoRepository.existsByObraId(id);
        boolean possuiReservas = reservaRepository.existsByObraId(id);

        if (possuiEmprestimos || possuiReservas) {
            throw new ExcecaoConflitoNegocio(mensagemObraComHistorico(
                    possuiEmprestimos,
                    possuiReservas));
        }

        // Força a operação ainda dentro do serviço para que eventuais conflitos
        // sejam traduzidos pelo handler da API antes da resposta HTTP 204.
        obraRepository.delete(obra);
        obraRepository.flush();
        armazenamentoCapa.removerDepoisDoCommit(obra.getNomeArquivoCapa());
    }

    private String mensagemObraComHistorico(
            boolean possuiEmprestimos,
            boolean possuiReservas) {
        if (possuiEmprestimos && possuiReservas) {
            return "Esta obra possui histórico de empréstimos e reservas e não pode ser excluída.";
        }

        if (possuiEmprestimos) {
            return "Esta obra possui histórico de empréstimos e não pode ser excluída.";
        }

        return "Esta obra possui histórico de reservas e não pode ser excluída.";
    }

    /**
     * Busca todas as obras com os relacionamentos usados pela tela. Como o
     * Open Session in View fica desativado, as coleções precisam ser
     * inicializadas antes do retorno do serviço.
     */
    @Transactional(readOnly = true)
    public List<Obra> listarTodas() {
        List<Obra> obras = obraRepository.findAllByBibliotecaId(
                bibliotecaAtual.obter().getId());
        obras.forEach(this::inicializarRelacionamentos);
        return obras;
    }

    /**
     * Busca uma obra específica por ID, forçando o carregamento
     * dos relacionamentos de autores e categorias.
     */
    @Transactional(readOnly = true)
    public Optional<Obra> buscarPorId(Long id) {
        Optional<Obra> obra = obraRepository.findByIdAndBibliotecaId(
                id,
                bibliotecaAtual.obter().getId());

        // Força a inicialização das coleções lazy para evitar
        // LazyInitializationException
        obra.ifPresent(this::inicializarRelacionamentos);

        return obra;
    }

    private void inicializarRelacionamentos(Obra obra) {
        obra.getAutores().size();
        obra.getCategorias().size();
    }

    private void copiarDadosEditaveis(Obra origem, Obra destino) {
        destino.setTitulo(origem.getTitulo());
        destino.setSubtitulo(origem.getSubtitulo());
        destino.setDescricao(origem.getDescricao());
        destino.setStatus(origem.getStatus());
        destino.setTipo(origem.getTipo());
        destino.setAnoPublicacao(origem.getAnoPublicacao());
        destino.setIsbn(origem.getIsbn());
        destino.setEdicao(origem.getEdicao());
        destino.setVolume(origem.getVolume());
        destino.setIdioma(origem.getIdioma());
        destino.setQuantidadePaginas(origem.getQuantidadePaginas());
        if (origem.getCodigoCdu() != null) {
            destino.setCodigoCdu(origem.getCodigoCdu());
        }
    }

    private void aplicarRelacionamentos(
            Obra obra,
            String autorNomes,
            String categoriasNomes) {
        obra.setAutores(resolverAutores(autorNomes));
        obra.setCategorias(resolverCategorias(categoriasNomes));
    }

    private List<Autor> resolverAutores(String nomes) {
        List<Autor> autores = new ArrayList<>();

        for (String nome : separarNomes(nomes)) {
            autores.add(autorRepository.findByNomeIgnoreCase(nome)
                    .orElseGet(() -> autorRepository.save(new Autor(nome))));
        }

        return autores;
    }

    private List<Categoria> resolverCategorias(String nomes) {
        List<Categoria> categorias = new ArrayList<>();

        for (String nome : separarNomes(nomes)) {
            categorias.add(categoriaRepository.findByNomeIgnoreCase(nome)
                    .orElseGet(() -> {
                        Categoria categoria = new Categoria();
                        categoria.setNome(nome);
                        return categoriaRepository.save(categoria);
                    }));
        }

        return categorias;
    }

    private List<String> separarNomes(String nomes) {
        if (nomes == null || nomes.isBlank()) {
            return List.of();
        }

        LinkedHashSet<String> nomesUnicos = new LinkedHashSet<>();

        for (String nome : nomes.split(",")) {
            String nomeLimpo = nome.trim();

            if (!nomeLimpo.isEmpty()) {
                nomesUnicos.add(nomeLimpo);
            }
        }

        return List.copyOf(nomesUnicos);
    }

}

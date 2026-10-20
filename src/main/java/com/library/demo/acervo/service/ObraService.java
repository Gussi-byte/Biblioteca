package com.library.demo.acervo.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.acervo.dto.NovoItemAcervoDTO;
import com.library.demo.acervo.model.Autor;
import com.library.demo.acervo.model.Categoria;
import com.library.demo.acervo.model.Obra;
import com.library.demo.acervo.repository.AutorRepository;
import com.library.demo.acervo.repository.CategoriaRepository;
import com.library.demo.acervo.repository.ObraRepository;
import com.library.demo.biblioteca.servico.ServicoBibliotecaAtual;
import com.library.demo.configuracao.PropriedadesUpload;
import com.library.demo.emprestimo.repository.EmprestimoRepository;
import com.library.demo.reserva.repository.ReservaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/**
 * Coordena o cadastro administrativo de obras, seus relacionamentos e capas.
 * Também sincroniza arquivos com o resultado da transação: capas novas são
 * removidas em rollback e capas substituídas somente depois do commit.
 */
@Service
public class ObraService {

    private static final Logger LOG = LoggerFactory.getLogger(ObraService.class);
    private static final Set<String> EXTENSOES_PERMITIDAS = Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".webp", ".avif");

    private final ObraRepository obraRepository;
    private final AutorRepository autorRepository;
    private final CategoriaRepository categoriaRepository;
    private final EmprestimoRepository emprestimoRepository;
    private final ReservaRepository reservaRepository;
    private final ServicoBibliotecaAtual bibliotecaAtual;
    private final EstruturaAcervoService estruturaAcervo;
    private final Path diretorioCapas;

    public ObraService(ObraRepository obraRepository,
            AutorRepository autorRepository,
            CategoriaRepository categoriaRepository,
            EmprestimoRepository emprestimoRepository,
            ReservaRepository reservaRepository,
            PropriedadesUpload propriedadesUpload,
            ServicoBibliotecaAtual bibliotecaAtual,
            EstruturaAcervoService estruturaAcervo) {
        this.obraRepository = obraRepository;
        this.autorRepository = autorRepository;
        this.categoriaRepository = categoriaRepository;
        this.emprestimoRepository = emprestimoRepository;
        this.reservaRepository = reservaRepository;
        this.diretorioCapas = propriedadesUpload.getDiretorio();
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
            NovoItemAcervoDTO itemAcervo) {
        NovoItemAcervoDTO dados = itemAcervo == null
                ? NovoItemAcervoDTO.compatibilidadeLegada()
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
            obra.setNomeArquivoCapa(salvarCapa(arquivoCapa));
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
            NovoItemAcervoDTO itemAcervo) {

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
            obraExistente.setNomeArquivoCapa(salvarCapa(arquivoCapa));
            removerDepoisDoCommit(capaAnterior);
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
        removerDepoisDoCommit(obra.getNomeArquivoCapa());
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

    private String salvarCapa(MultipartFile arquivo) {
        // MIME e extensão são validados em conjunto antes de qualquer escrita.
        String tipo = arquivo.getContentType();
        if (tipo == null || !tipo.toLowerCase(Locale.ROOT).startsWith("image/"))
            throw new IllegalArgumentException("O arquivo da capa deve ser uma imagem.");

        String original = Optional.ofNullable(arquivo.getOriginalFilename()).orElse("");
        String nomeNormalizado = original.replace('\\', '/');
        String nomeBase = nomeNormalizado.substring(nomeNormalizado.lastIndexOf('/') + 1);
        int indiceExtensao = nomeBase.lastIndexOf('.');
        String extensao = indiceExtensao >= 0
                ? nomeBase.substring(indiceExtensao).toLowerCase(Locale.ROOT)
                : "";
        if (!EXTENSOES_PERMITIDAS.contains(extensao))
            throw new IllegalArgumentException("Formato de capa não permitido.");

        String nomeSeguro = UUID.randomUUID() + extensao;
        Path destino = resolverCapa(nomeSeguro);
        try (InputStream conteudo = arquivo.getInputStream()) {
            Files.createDirectories(diretorioCapas);
            Files.copy(conteudo, destino);
        } catch (IOException erro) {
            throw new IllegalStateException("Erro ao armazenar a capa da obra.", erro);
        }

        removerEmCasoDeRollback(nomeSeguro);
        return nomeSeguro;
    }

    private Path resolverCapa(String nomeArquivo) {
        Path caminho = diretorioCapas.resolve(nomeArquivo).normalize();
        if (!caminho.startsWith(diretorioCapas))
            throw new IllegalArgumentException("Nome de arquivo de capa inválido.");
        return caminho;
    }

    private void removerEmCasoDeRollback(String nomeArquivo) {
        // Compensa o arquivo gravado caso a transação do banco não confirme.
        if (!TransactionSynchronizationManager.isSynchronizationActive())
            return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED)
                    removerArquivoSilenciosamente(nomeArquivo);
            }
        });
    }

    private void removerDepoisDoCommit(String nomeArquivo) {
        // A capa antiga só sai quando a referência nova está confirmada no banco.
        if (nomeArquivo == null || nomeArquivo.isBlank())
            return;
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            removerArquivoSilenciosamente(nomeArquivo);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                removerArquivoSilenciosamente(nomeArquivo);
            }
        });
    }

    private void removerArquivoSilenciosamente(String nomeArquivo) {
        try {
            Files.deleteIfExists(resolverCapa(nomeArquivo));
        } catch (IOException | IllegalArgumentException erro) {
            LOG.warn("Não foi possível remover a capa {}", nomeArquivo, erro);
        }
    }
}

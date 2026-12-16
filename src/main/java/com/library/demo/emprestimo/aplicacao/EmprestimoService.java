package com.library.demo.emprestimo.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.persistencia.ObraRepository;
import com.library.demo.acervo.aplicacao.CirculacaoAcervoService;
import com.library.demo.acervo.aplicacao.CirculacaoAcervoService.ContextoCirculacao;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.emprestimo.aplicacao.dto.EmprestimoPerfilResponse;
import com.library.demo.emprestimo.aplicacao.dto.EmprestimoCriacaoRequest;
import com.library.demo.emprestimo.persistencia.SolicitacaoRenovacaoRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.emprestimo.dominio.StatusSolicitacaoRenovacao;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/**
 * Orquestra retirada, devolução, exclusão e consultas de empréstimos. Mantém o
 * status da obra consistente e dispara as notificações relacionadas ao fluxo.
 */
@Service
public class EmprestimoService {
    private final EmprestimoRepository emprestimoRepository;
    private final ObraRepository obraRepository;
    private final UsuarioRepository usuarioRepository;
    private final ServicoNotificacao servicoNotificacao;
    private final SolicitacaoRenovacaoRepository solicitacaoRenovacaoRepository;
    private final Clock clock;
    private final ServicoBibliotecaAtual bibliotecaAtual;
    private final SincronizadorAcervoLegado estruturaAcervo;
    private final CirculacaoAcervoService circulacaoAcervo;
    private final ServicoVinculoBiblioteca vinculos;

    public EmprestimoService(
            EmprestimoRepository emprestimoRepository,
            ObraRepository obraRepository,
            UsuarioRepository usuarioRepository,
            ServicoNotificacao servicoNotificacao,
            SolicitacaoRenovacaoRepository solicitacaoRenovacaoRepository,
            Clock clock,
            ServicoBibliotecaAtual bibliotecaAtual,
            SincronizadorAcervoLegado estruturaAcervo,
            CirculacaoAcervoService circulacaoAcervo,
            ServicoVinculoBiblioteca vinculos) {
        this.emprestimoRepository = emprestimoRepository;
        this.obraRepository = obraRepository;
        this.usuarioRepository = usuarioRepository;
        this.servicoNotificacao = servicoNotificacao;
        this.solicitacaoRenovacaoRepository = solicitacaoRenovacaoRepository;
        this.clock = clock;
        this.bibliotecaAtual = bibliotecaAtual;
        this.estruturaAcervo = estruturaAcervo;
        this.circulacaoAcervo = circulacaoAcervo;
        this.vinculos = vinculos;
    }

    private long calcularDiasRestantes(LocalDate dataDevolucaoPrevista) {
        return ChronoUnit.DAYS.between(
                LocalDate.now(clock),
                dataDevolucaoPrevista);
    }

    private String calcularPrazo(LocalDate dataDevolucaoPrevista) {
        long dias = calcularDiasRestantes(dataDevolucaoPrevista);

        if (dias > 1) {
            return dias + " dias restantes";
        }

        if (dias == 1) {
            return "1 dia restante";
        }

        if (dias == 0) {
            return "Vence hoje";
        }

        if (dias == -1) {
            return "1 dia em atraso";
        }

        return Math.abs(dias) + " dias em atraso";
    }

    /** Lista ativos e devoluções do mês, preservando o histórico persistido. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listar() {
        Long bibliotecaId = bibliotecaAtual.obter().getId();
        LocalDate inicioMes = LocalDate.now(clock).withDayOfMonth(1);
        Set<Long> emprestimosComHistorico = new HashSet<>(
                solicitacaoRenovacaoRepository
                        .findEmprestimoIdsComHistoricoByBibliotecaId(bibliotecaId));

        return emprestimoRepository
                .consultarFilaAdministrativa(
                        bibliotecaId, StatusEmprestimo.ATIVO,
                        inicioMes, inicioMes.plusMonths(1))
                .stream()
                .map(emprestimo -> paraResposta(
                        emprestimo,
                        !emprestimosComHistorico.contains(emprestimo.getId())))
                .toList();
    }

    /** Monta as obras disponíveis e os leitores ativos aceitos pelo formulário. */
    @Transactional(readOnly = true)
    public Map<String, Object> opcoes() {
        List<Map<String, Object>> obras = obraRepository
                .findDistinctByBibliotecaIdAndStatus(
                        bibliotecaAtual.obter().getId(), StatusObra.DISPONIVEL)
                .stream()
                .map(o -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", o.getId());
                    m.put("titulo", o.getTitulo());
                    m.put("isbn", o.getIsbn());
                    String autor = (o.getAutores() == null || o.getAutores().isEmpty()) ? "Autor não informado"
                            : o.getAutores().get(0).getNome();
                    m.put("autor", autor);
                    return m;
                }).toList();
        List<Map<String, Object>> usuarios = vinculos
                .listarUsuariosAtivosDaBibliotecaAtual().stream()
                .map(u -> Map.<String, Object>of("id", u.getId(), "nome", u.getNomeUsuario(), "email", u.getEmail()))
                .toList();
        return Map.of("obras", obras, "usuarios", usuarios);
    }

    /** Valida a retirada, bloqueia a obra e registra empréstimo e notificação. */
    @Transactional
    public Map<String, Object> criar(EmprestimoCriacaoRequest dto) {
        if (dto == null || dto.getObraId() == null || dto.getUsuarioId() == null || dto.getDataEmprestimo() == null
                || dto.getDataDevolucaoPrevista() == null)
            throw new IllegalArgumentException("Obra, usuário e datas são obrigatórios.");
        if (dto.getDataDevolucaoPrevista().isBefore(dto.getDataEmprestimo()))
            throw new IllegalArgumentException("A previsão de devolução não pode ser anterior à data do empréstimo.");

        // Criação de empréstimos e reservas bloqueia primeiro o usuário e depois
        // a obra, evitando a inversão de locks entre essas duas operações.
        Long bibliotecaId = bibliotecaAtual.obter().getId();
        Usuario usuario = obterUsuarioAtivo(dto.getUsuarioId());
        Obra obra = obraRepository.findByIdAndBibliotecaIdForUpdate(
                dto.getObraId(),
                bibliotecaId)
                .orElseThrow(() -> new IllegalArgumentException("Obra não encontrada."));
        ContextoCirculacao contexto = circulacaoAcervo.bloquearPorObra(obra);
        Exemplar exemplar = contexto.exemplar();
        if (obra.getStatus() != StatusObra.DISPONIVEL
                || emprestimoRepository.existsByExemplarIdAndStatus(
                        exemplar.getId(), StatusEmprestimo.ATIVO))
            throw new IllegalArgumentException("Esta obra não está disponível para empréstimo.");

        Emprestimo e = new Emprestimo();
        e.vincularAoAcervo(obra, contexto.registro(), exemplar);
        e.setUsuario(usuario);
        e.setDataEmprestimo(dto.getDataEmprestimo());
        e.setDataDevolucaoPrevista(dto.getDataDevolucaoPrevista());
        e.setObservacoes(dto.getObservacoes());
        exemplar.emprestar();
        circulacaoAcervo.salvar(exemplar);
        obra.setStatus(StatusObra.EMPRESTADO);
        salvarStatusDaObra(obra);

        Emprestimo emprestimoSalvo = emprestimoRepository.save(e);

        servicoNotificacao.notificarEmprestimoRealizado(emprestimoSalvo);

        return paraResposta(emprestimoSalvo);
    }

    /** Finaliza o empréstimo, rejeita renovações pendentes e libera a obra. */
    @Transactional
    public Map<String, Object> devolver(Long id) {
        // Renovação e devolução seguem a mesma ordem de lock: empréstimo primeiro.
        Long bibliotecaId = bibliotecaAtual.obter().getId();
        Emprestimo e = emprestimoRepository.bloquearPorIdEBiblioteca(id, bibliotecaId)
                .orElseThrow(() -> new IllegalArgumentException("Empréstimo não encontrado."));
        if (e.getStatus() == StatusEmprestimo.DEVOLVIDO)
            return paraResposta(e);
        e.setStatus(StatusEmprestimo.DEVOLVIDO);
        e.setDataDevolucaoReal(LocalDate.now(clock));

        LocalDateTime agora = LocalDateTime.now(clock);
        solicitacaoRenovacaoRepository
                .findByEmprestimoIdAndStatus(id, StatusSolicitacaoRenovacao.PENDENTE)
                .forEach(pedido -> {
                    pedido.rejeitar("Empréstimo devolvido antes da análise da renovação.", agora);
                    servicoNotificacao.notificarRenovacaoRejeitada(e);
                });
        Exemplar exemplar = circulacaoAcervo.bloquearExemplar(
                e.getExemplar(), bibliotecaId);
        exemplar.registrarDevolucao();
        circulacaoAcervo.salvar(exemplar);
        e.getObra().setStatus(StatusObra.DISPONIVEL);
        salvarStatusDaObra(e.getObra());
        return paraResposta(emprestimoRepository.save(e));
    }

    /**
     * Exclui apenas registros sem histórico de renovação e devolve a obra ao
     * acervo quando o empréstimo ainda estava ativo.
     */
    @Transactional
    public void excluir(Long id) {

        Long bibliotecaId = bibliotecaAtual.obter().getId();
        Emprestimo emprestimo = emprestimoRepository
                .bloquearPorIdEBiblioteca(id, bibliotecaId)
                .orElseThrow(() -> new IllegalArgumentException("Empréstimo não encontrado."));

        // Histórico de renovações é auditável e não deve ser excluído em cascata.
        if (solicitacaoRenovacaoRepository.existsByEmprestimoId(id)) {
            throw new ExcecaoConflitoNegocio(
                    "Este empréstimo possui histórico de renovação e não pode ser excluído.");
        }

        if (emprestimo.getStatus() == StatusEmprestimo.ATIVO) {

            Obra obra = emprestimo.getObra();

            if (obra != null) {
                Exemplar exemplar = circulacaoAcervo.bloquearExemplar(
                        emprestimo.getExemplar(), bibliotecaId);
                exemplar.registrarDevolucao();
                circulacaoAcervo.salvar(exemplar);
                obra.setStatus(StatusObra.DISPONIVEL);
                salvarStatusDaObra(obra);
            }
        }

        emprestimoRepository.delete(emprestimo);
    }

    /** Descarta a circulação na remoção pelo gestor, liberando os exemplares ativos. */
    @Transactional
    public void descartarDoUsuario(Long usuarioId) {
        Long bibliotecaId = bibliotecaAtual.obter().getId();
        var registros = emprestimoRepository.bloquearPorUsuarioEBiblioteca(usuarioId, bibliotecaId);
        // Mesma ordem da renovação: empréstimos antes de suas solicitações.
        solicitacaoRenovacaoRepository.deleteByEmprestimoUsuarioIdAndEmprestimoBibliotecaId(usuarioId, bibliotecaId);
        solicitacaoRenovacaoRepository.flush();
        registros.forEach(emprestimo -> excluir(emprestimo.getId()));
        emprestimoRepository.flush();
    }

    private void salvarStatusDaObra(Obra obra) {
        obraRepository.save(obra);
        estruturaAcervo.sincronizarStatusCom(obra);
    }

    /** Projeta o histórico do leitor com os dias restantes calculados hoje. */
    @Transactional(readOnly = true)
    public List<EmprestimoPerfilResponse> listarDoUsuario(Long usuarioId) {
        return emprestimoRepository
                .findDistinctByUsuarioIdAndBibliotecaIdOrderByDataEmprestimoDescIdDesc(
                        usuarioId,
                        bibliotecaAtual.obter().getId())
                .stream().map(e -> {
                    Obra o = e.getObra();
                    String autor = o.getAutores() == null || o.getAutores().isEmpty()
                            ? "Autor não informado"
                            : o.getAutores().get(0).getNome();
                    String categoria = o.getCategorias() == null || o.getCategorias().isEmpty()
                            ? "Obra"
                            : o.getCategorias().get(0).getNome();
                    return new EmprestimoPerfilResponse(
                            e.getId(), o.getId(), e.getExemplar().getId(),
                            e.getExemplar().getCodigoTombo(), o.getTitulo(), autor,
                            o.getNomeArquivoCapa(), categoria, o.getDescricao(),
                            o.getAnoPublicacao(), o.getEdicao(), o.getIsbn(),
                            o.getQuantidadePaginas(), o.getIdioma(),
                            e.getDataEmprestimo(), e.getDataDevolucaoPrevista(),
                            e.getDataDevolucaoReal(), e.getStatus().name(),
                            calcularDiasRestantes(e.getDataDevolucaoPrevista()));
                }).toList();
    }

    private Map<String, Object> paraResposta(Emprestimo e) {
        return paraResposta(
                e,
                !solicitacaoRenovacaoRepository.existsByEmprestimoId(e.getId()));
    }

    private Map<String, Object> paraResposta(
            Emprestimo e,
            boolean podeExcluir) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("dataEmprestimo", e.getDataEmprestimo());
        m.put("dataDevolucaoPrevista", e.getDataDevolucaoPrevista());
        m.put("dataDevolucaoReal", e.getDataDevolucaoReal());
        m.put("observacoes", e.getObservacoes());
        m.put("prazo", calcularPrazo(e.getDataDevolucaoPrevista()));
        m.put("diasRestantes", calcularDiasRestantes(e.getDataDevolucaoPrevista()));
        String statusVisual = e.getStatus() == StatusEmprestimo.DEVOLVIDO ? "DEVOLVIDO"
                : (e.getDataDevolucaoPrevista().isBefore(LocalDate.now(clock)) ? "ATRASADO" : "EMPRESTADO");
        m.put("status", statusVisual);
        m.put("podeExcluir", podeExcluir);
        if (!podeExcluir) {
            m.put(
                    "restricaoExclusao",
                    "Este empréstimo possui histórico de renovação e deve ser preservado.");
        }
        if (e.getExemplar() != null) {
            m.put("exemplarId", e.getExemplar().getId());
            m.put("codigoTombo", e.getExemplar().getCodigoTombo());
        }
        if (e.getReservaOrigem() != null) {
            m.put("reservaId", e.getReservaOrigem().getId());
        }
        Obra o = e.getObra();
        Usuario u = e.getUsuario();
        String autor = (o.getAutores() == null || o.getAutores().isEmpty()) ? "Autor não informado"
                : o.getAutores().get(0).getNome();
        m.put("obra", Map.of("id", o.getId(), "titulo", o.getTitulo(), "isbn", o.getIsbn() == null ? "" : o.getIsbn(),
                "autor", autor, "capa", o.getNomeArquivoCapa() == null ? "" : o.getNomeArquivoCapa()));
        m.put("usuario", Map.of("id", u.getId(), "nome", u.getNomeUsuario(), "email", u.getEmail()));
        return m;
    }

    private Usuario obterUsuarioAtivo(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado."));
        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw new IllegalArgumentException("O usuário selecionado está inativo.");
        }
        vinculos.bloquearVinculoAtivo(usuario);
        return usuario;
    }
}

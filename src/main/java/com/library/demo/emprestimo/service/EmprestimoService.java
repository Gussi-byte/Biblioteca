package com.library.demo.emprestimo.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.emprestimo.dto.NovoEmprestimoDTO;
import com.library.demo.emprestimo.model.Emprestimo;
import com.library.demo.acervo.model.Obra;
import com.library.demo.emprestimo.model.StatusEmprestimo;
import com.library.demo.acervo.model.StatusObra;
import com.library.demo.usuario.model.Usuario;
import com.library.demo.emprestimo.repository.EmprestimoRepository;
import com.library.demo.acervo.repository.ObraRepository;
import com.library.demo.usuario.repository.UsuarioRepository;

import com.library.demo.notificacao.service.NotificacaoService;

@Service
public class EmprestimoService {
    private final EmprestimoRepository emprestimoRepository;
    private final ObraRepository obraRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacaoService notificacaoService;

    public EmprestimoService(
            EmprestimoRepository emprestimoRepository,
            ObraRepository obraRepository,
            UsuarioRepository usuarioRepository,
            NotificacaoService notificacaoService) {
        this.emprestimoRepository = emprestimoRepository;
        this.obraRepository = obraRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacaoService = notificacaoService;
    }

    private long calcularDiasRestantes(LocalDate dataDevolucaoPrevista) {
        return ChronoUnit.DAYS.between(
                LocalDate.now(),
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

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listar() {
        return emprestimoRepository.findAllByOrderByDataEmprestimoDescIdDesc().stream().map(this::paraResposta)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> opcoes() {
        List<Map<String, Object>> obras = obraRepository.findAll().stream()
                .filter(o -> o.getStatus() == StatusObra.DISPONIVEL)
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
        List<Map<String, Object>> usuarios = usuarioRepository.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getAtivo()))
                .map(u -> Map.<String, Object>of("id", u.getId(), "nome", u.getNomeUsuario(), "email", u.getEmail()))
                .toList();
        return Map.of("obras", obras, "usuarios", usuarios);
    }

    @Transactional
    public Map<String, Object> criar(NovoEmprestimoDTO dto) {
        if (dto == null || dto.getObraId() == null || dto.getUsuarioId() == null || dto.getDataEmprestimo() == null
                || dto.getDataDevolucaoPrevista() == null)
            throw new IllegalArgumentException("Obra, usuário e datas são obrigatórios.");
        if (dto.getDataDevolucaoPrevista().isBefore(dto.getDataEmprestimo()))
            throw new IllegalArgumentException("A previsão de devolução não pode ser anterior à data do empréstimo.");

        Obra obra = obraRepository.findById(dto.getObraId())
                .orElseThrow(() -> new IllegalArgumentException("Obra não encontrada."));
        Usuario usuario = usuarioRepository.findById(dto.getUsuarioId())
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado."));
        if (!Boolean.TRUE.equals(usuario.getAtivo()))
            throw new IllegalArgumentException("O usuário selecionado está inativo.");
        if (obra.getStatus() != StatusObra.DISPONIVEL
                || emprestimoRepository.existsByObraIdAndStatus(obra.getId(), StatusEmprestimo.ATIVO))
            throw new IllegalArgumentException("Esta obra não está disponível para empréstimo.");

        Emprestimo e = new Emprestimo();
        e.setObra(obra);
        e.setUsuario(usuario);
        e.setDataEmprestimo(dto.getDataEmprestimo());
        e.setDataDevolucaoPrevista(dto.getDataDevolucaoPrevista());
        e.setObservacoes(dto.getObservacoes());
        obra.setStatus(StatusObra.EMPRESTADO);
        obraRepository.save(obra);

        Emprestimo emprestimoSalvo = emprestimoRepository.save(e);

        notificacaoService.notificarEmprestimoRealizado(emprestimoSalvo);

        return paraResposta(emprestimoSalvo);
    }

    @Transactional
    public Map<String, Object> devolver(Long id) {
        Emprestimo e = emprestimoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Empréstimo não encontrado."));
        if (e.getStatus() == StatusEmprestimo.DEVOLVIDO)
            return paraResposta(e);
        e.setStatus(StatusEmprestimo.DEVOLVIDO);
        e.setDataDevolucaoReal(LocalDate.now());
        e.getObra().setStatus(StatusObra.DISPONIVEL);
        obraRepository.save(e.getObra());
        return paraResposta(emprestimoRepository.save(e));
    }

    @Transactional
    public void excluir(Long id) {

        Emprestimo emprestimo = emprestimoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Empréstimo não encontrado."));

        if (emprestimo.getStatus() == StatusEmprestimo.ATIVO) {

            Obra obra = emprestimo.getObra();

            if (obra != null) {
                obra.setStatus(StatusObra.DISPONIVEL);
                obraRepository.save(obra);
            }
        }

        emprestimoRepository.delete(emprestimo);
    }

    private Map<String, Object> paraResposta(Emprestimo e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("dataEmprestimo", e.getDataEmprestimo());
        m.put("dataDevolucaoPrevista", e.getDataDevolucaoPrevista());
        m.put("dataDevolucaoReal", e.getDataDevolucaoReal());
        m.put("observacoes", e.getObservacoes());
        m.put("prazo", calcularPrazo(e.getDataDevolucaoPrevista()));
        m.put("diasRestantes", calcularDiasRestantes(e.getDataDevolucaoPrevista()));
        String statusVisual = e.getStatus() == StatusEmprestimo.DEVOLVIDO ? "DEVOLVIDO"
                : (e.getDataDevolucaoPrevista().isBefore(LocalDate.now()) ? "ATRASADO" : "EMPRESTADO");
        m.put("status", statusVisual);
        Obra o = e.getObra();
        Usuario u = e.getUsuario();
        String autor = (o.getAutores() == null || o.getAutores().isEmpty()) ? "Autor não informado"
                : o.getAutores().get(0).getNome();
        m.put("obra", Map.of("id", o.getId(), "titulo", o.getTitulo(), "isbn", o.getIsbn() == null ? "" : o.getIsbn(),
                "autor", autor, "capa", o.getNomeArquivoCapa() == null ? "" : o.getNomeArquivoCapa()));
        m.put("usuario", Map.of("id", u.getId(), "nome", u.getNomeUsuario(), "email", u.getEmail()));
        return m;
    }
}

package com.library.demo.reserva.aplicacao;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import com.library.demo.reserva.dominio.SituacaoReservas;
import com.library.demo.reserva.aplicacao.dto.PaginaReservasResponse;
import com.library.demo.compartilhado.LimitesPaginacao;
import org.springframework.data.domain.PageRequest;
import com.library.demo.reserva.aplicacao.dto.ReservaAcervoResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.reserva.configuracao.PropriedadesReserva;
import com.library.demo.reserva.aplicacao.dto.ReservaResponse;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.aplicacao.CirculacaoAcervoService;
import com.library.demo.acervo.aplicacao.CirculacaoAcervoService.ContextoCirculacao;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.reserva.persistencia.ReservaObraRepository;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.usuario.persistencia.UsuarioRepository;

import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;

/**
 * Coordena o ciclo completo de reservas e sincroniza o status da obra. Os
 * locks do repositório evitam que reserva e empréstimo consumam a mesma obra.
 */
@Service
public class ReservaService {

    private static final List<StatusReserva> STATUS_BLOQUEANTES = List.of(
            StatusReserva.PENDENTE,
            StatusReserva.APROVADA);

    private final ReservaRepository reservaRepository;
    private final ReservaObraRepository obraRepository;
    private final UsuarioRepository usuarioRepository;
    private final ReservaMapper reservaMapper;
    private final PropriedadesReserva propriedades;
    private final ServicoNotificacao servicoNotificacao;
    private final Clock clock;
    private final ServicoBibliotecaAtual bibliotecaAtual;
    private final SincronizadorAcervoLegado estruturaAcervo;
    private final CirculacaoAcervoService circulacaoAcervo;
    private final ServicoVinculoBiblioteca vinculos;

    public ReservaService(
            ReservaRepository reservaRepository,
            ReservaObraRepository obraRepository,
            UsuarioRepository usuarioRepository,
            ReservaMapper reservaMapper,
            PropriedadesReserva propriedades,
            ServicoNotificacao servicoNotificacao,
            Clock clock,
            ServicoBibliotecaAtual bibliotecaAtual,
            SincronizadorAcervoLegado estruturaAcervo,
            CirculacaoAcervoService circulacaoAcervo,
            ServicoVinculoBiblioteca vinculos) {
        this.reservaRepository = reservaRepository;
        this.obraRepository = obraRepository;
        this.usuarioRepository = usuarioRepository;
        this.reservaMapper = reservaMapper;
        this.propriedades = propriedades;
        this.servicoNotificacao = servicoNotificacao;
        this.clock = clock;
        this.bibliotecaAtual = bibliotecaAtual;
        this.estruturaAcervo = estruturaAcervo;
        this.circulacaoAcervo = circulacaoAcervo;
        this.vinculos = vinculos;
    }

    /** Cria uma reserva para o leitor autenticado. */
    @Transactional
    public ReservaResponse criarParaUsuario(Long usuarioId, Long obraId) {
        Usuario usuario = obterUsuarioAtivo(usuarioId);
        return criar(usuario, obraId);
    }

    /** Cria uma reserva em nome de um leitor escolhido pela administração. */
    @Transactional
    public ReservaResponse criarAdministrativa(Long usuarioId, Long obraId) {
        Usuario usuario = obterUsuarioAtivo(usuarioId);
        return criar(usuario, obraId);
    }

    /** Leitura pura: expiração continua no agendamento e nos comandos, sem varredura por GET. */
    @Transactional(readOnly = true)
    public PaginaReservasResponse listarDoUsuario(Long usuarioId, int pagina, int tamanho, SituacaoReservas situacao) {
        validarId(usuarioId, "Usuário inválido.");
        LimitesPaginacao.validar(pagina, tamanho, 50);
        if (situacao == null) throw new IllegalArgumentException("Situação de reservas inválida.");
        Long bibliotecaId = bibliotecaAtual.obter().getId();
        var resultado = reservaRepository.consultarPaginaDoUsuario(usuarioId, bibliotecaId,
                situacao.estados(), PageRequest.of(pagina, tamanho));
        if (resultado.isEmpty() && pagina > 0) {
            int ultima = Math.max(0, resultado.getTotalPages() - 1);
            resultado = reservaRepository.consultarPaginaDoUsuario(usuarioId, bibliotecaId,
                    situacao.estados(), PageRequest.of(ultima, tamanho));
        }
        return new PaginaReservasResponse(resultado.getContent().stream().map(reservaMapper::paraResposta).toList(),
                resultado.getNumber(), tamanho, resultado.getTotalElements(), Math.max(1, resultado.getTotalPages()));
    }

    /** Leitura limitada aos cards visíveis; não percorre histórico nem dispara limpeza global. */
    @Transactional(readOnly = true)
    public List<ReservaAcervoResponse> consultarNoAcervo(Long usuarioId, List<Long> obras) {
        validarId(usuarioId, "Usuário inválido.");
        if (obras == null || obras.isEmpty() || obras.size() > 36
                || obras.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("Informe até 36 obras válidas.");
        }
        var resultado = reservaRepository.consultarNoAcervo(usuarioId, bibliotecaAtual.obter().getId(),
                obras.stream().distinct().toList(), STATUS_BLOQUEANTES, PageRequest.of(0, 37));
        if (resultado.size() > 36 || resultado.stream().map(reserva -> reserva.getObraId()).distinct().count() != resultado.size()) {
            throw new ExcecaoConflitoNegocio("Não foi possível confirmar suas reservas. Consulte seu perfil.");
        }
        return resultado.stream().map(r -> new ReservaAcervoResponse(r.getId(), r.getStatus(), r.getObraId())).toList();
    }

    @Transactional
    public List<ReservaResponse> listarTodas() {
        expirarVencidas();

        return reservaRepository
                .findAllByBibliotecaIdOrderByCriadoEmDesc(
                        bibliotecaAtual.obter().getId())
                .stream()
                .map(reservaMapper::paraResposta)
                .toList();
    }

    /** Aprova a solicitação e inicia a janela configurada para retirada. */
    @Transactional
    public ReservaResponse aprovarAdministrativa(Long reservaId) {
        validarId(reservaId, "Reserva inválida.");

        Reserva reserva = reservaRepository.findByIdAndBibliotecaId(
                reservaId,
                bibliotecaAtual.obter().getId())
                .orElseThrow(() -> new IllegalArgumentException("Reserva não encontrada."));

        if (!reserva.getStatus().permiteAprovacao()) {
            throw new IllegalArgumentException(
                    "Somente reservas pendentes podem ser aprovadas.");
        }

        LocalDateTime agora = LocalDateTime.now(clock);
        LocalDateTime expiraEm = agora.plusDays(propriedades.getPrazoDias());

        reserva.aprovar(agora, expiraEm);

        Reserva reservaSalva = reservaRepository.save(reserva);

        servicoNotificacao.notificarReservaAprovada(reservaSalva);

        return reservaMapper.paraResposta(reservaSalva);
    }

    /** Rejeita a solicitação, libera a obra e notifica o leitor. */
    @Transactional
    public ReservaResponse rejeitarAdministrativa(Long reservaId) {
        validarId(reservaId, "Reserva inválida.");

        Reserva reserva = reservaRepository.findByIdAndBibliotecaId(
                reservaId,
                bibliotecaAtual.obter().getId())
                .orElseThrow(() -> new IllegalArgumentException("Reserva não encontrada."));

        if (!reserva.getStatus().permiteRejeicao()) {
            throw new IllegalArgumentException(
                    "Somente reservas pendentes podem ser rejeitadas.");
        }

        LocalDateTime agora = LocalDateTime.now(clock);

        reserva.rejeitar(agora);
        liberarObraSeReservada(reserva);

        Reserva reservaSalva = reservaRepository.save(reserva);

        servicoNotificacao.notificarReservaRejeitada(reservaSalva);

        return reservaMapper.paraResposta(reservaSalva);
    }

    /** Encerra as reservas em andamento quando o gestor remove o vínculo institucional. */
    @Transactional
    public void encerrarDoUsuario(Long usuarioId) {
        var reservas = reservaRepository.bloquearPorUsuarioBibliotecaEStatus(usuarioId,
                bibliotecaAtual.obter().getId(), List.of(StatusReserva.PENDENTE, StatusReserva.APROVADA));
        for (Reserva reserva : reservas) {
            if (reserva.getStatus() == StatusReserva.PENDENTE) {
                rejeitarAdministrativa(reserva.getId());
            } else {
                cancelarAdministrativa(reserva.getId());
            }
        }
        reservaRepository.flush();
    }

    /** Cancela uma reserva somente quando ela pertence ao leitor informado. */
    @Transactional
    public ReservaResponse cancelarDoUsuario(Long reservaId, Long usuarioId) {
        validarId(reservaId, "Reserva inválida.");
        validarId(usuarioId, "Usuário inválido.");

        Reserva reserva = reservaRepository
                .bloquearPorIdUsuarioEBiblioteca(
                        reservaId,
                        usuarioId,
                        bibliotecaAtual.obter().getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reserva não encontrada para o usuário autenticado."));

        return cancelarOuExpirar(reserva);
    }

    @Transactional
    public ReservaResponse cancelarAdministrativa(Long reservaId) {
        validarId(reservaId, "Reserva inválida.");

        Reserva reserva = reservaRepository.bloquearPorIdEBiblioteca(
                reservaId,
                bibliotecaAtual.obter().getId())
                .orElseThrow(() -> new IllegalArgumentException("Reserva não encontrada."));

        return cancelarOuExpirar(reserva);
    }

    /**
     * Expira apenas reservas aprovadas cujo prazo de retirada terminou.
     * Reservas pendentes não possuem prazo de expiração.
     */
    @Transactional
    public int expirarVencidas() {
        return expirarVencidas(bibliotecaAtual.obter().getId());
    }

    /** Expira até 100 itens por transação; chamada pelo proxy, sem contexto de navegação. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int expirarVencidasNaBiblioteca(Long bibliotecaId) {
        validarId(bibliotecaId, "A biblioteca da expiração é obrigatória.");
        LocalDateTime agora = LocalDateTime.now(clock);
        var vencidas = reservaRepository
                .findTop100ByStatusAndBibliotecaIdAndExpiraEmLessThanEqualOrderByExpiraEmAscIdAsc(
                        StatusReserva.APROVADA, bibliotecaId, agora);
        return expirar(vencidas, agora);
    }

    private int expirarVencidas(Long bibliotecaId) {
        LocalDateTime agora = LocalDateTime.now(clock);

        List<Reserva> vencidas = reservaRepository
                .findByStatusAndBibliotecaIdAndExpiraEmLessThanEqual(
                        StatusReserva.APROVADA,
                        bibliotecaId,
                        agora);

        return expirar(vencidas, agora);
    }

    private int expirar(List<Reserva> vencidas, LocalDateTime agora) {
        vencidas.forEach(reserva -> expirar(reserva, agora));
        return vencidas.size();
    }

    private ReservaResponse criar(Usuario usuario, Long obraId) {
        // O lock mantém atômicas a validação e a troca de disponibilidade.
        validarId(obraId, "A obra da reserva é obrigatória.");

        Long bibliotecaId = bibliotecaAtual.obter().getId();
        Obra obra = obraRepository.findByIdAndBibliotecaIdForUpdate(
                obraId,
                bibliotecaId)
                .orElseThrow(() -> new IllegalArgumentException("Obra não encontrada."));
        ContextoCirculacao contexto = circulacaoAcervo.bloquearPorObra(obra);
        RegistroAcervo registro = contexto.registro();
        Exemplar exemplar = contexto.exemplar();

        LocalDateTime agora = LocalDateTime.now(clock);

        sincronizarReservaBloqueanteDaObra(obra, contexto, agora);

        /*
         * Primeiro verificamos as reservas bloqueantes para produzir mensagens
         * específicas e também proteger contra eventual inconsistência entre
         * o status da obra e a tabela de reservas.
         */
        if (reservaRepository.existsByUsuarioIdAndRegistroAcervoIdAndStatusIn(
                usuario.getId(),
                registro.getId(),
                STATUS_BLOQUEANTES)) {

            throw new IllegalArgumentException(
                    "Você já possui uma reserva pendente ou aprovada para esta obra.");
        }

        if (reservaRepository.existsByRegistroAcervoIdAndStatusIn(
                registro.getId(),
                STATUS_BLOQUEANTES)) {

            throw new IllegalArgumentException(
                    "Esta obra já possui uma reserva pendente ou aprovada.");
        }

        if (obra.getStatus() != StatusObra.DISPONIVEL) {
            throw new IllegalArgumentException(
                    "Esta obra não está disponível para reserva.");
        }

        Reserva reserva = Reserva.builder()
                .obra(obra)
                .registroAcervo(registro)
                .usuario(usuario)
                .criadoEm(agora)
                .build();

        exemplar.reservar();
        circulacaoAcervo.salvar(exemplar);
        obra.setStatus(StatusObra.RESERVADO);
        salvarStatusDaObra(obra);

        return reservaMapper.paraResposta(reservaRepository.save(reserva));
    }

    /**
     * Corrige uma reserva aprovada que já venceu antes de uma nova tentativa
     * de reserva da mesma obra. Uma reserva pendente continua bloqueando a obra
     * porque ainda aguarda decisão administrativa.
     */
    private void sincronizarReservaBloqueanteDaObra(
            Obra obra,
            ContextoCirculacao contexto,
            LocalDateTime agora) {

        reservaRepository
                .findFirstByRegistroAcervoIdAndStatusIn(
                        contexto.registro().getId(),
                        STATUS_BLOQUEANTES)
                .filter(reserva -> reserva.estaExpiradaEm(agora))
                .ifPresent(reserva -> {
                    reserva.expirar(agora);
                    reservaRepository.save(reserva);

                    if (obra.getStatus() == StatusObra.RESERVADO) {
                        contexto.exemplar().liberarReserva();
                        circulacaoAcervo.salvar(contexto.exemplar());
                        obra.setStatus(StatusObra.DISPONIVEL);
                        salvarStatusDaObra(obra);
                    }
                });
    }

    private ReservaResponse cancelarOuExpirar(Reserva reserva) {
        // A reserva já está bloqueada, como na retirada, antes de alterar estado/obra.
        LocalDateTime agora = LocalDateTime.now(clock);

        if (reserva.estaExpiradaEm(agora)) {
            expirar(reserva, agora);
            return reservaMapper.paraResposta(reserva);
        }

        if (!reserva.getStatus().permiteCancelamento()) {
            throw new ExcecaoConflitoNegocio(
                    "Esta reserva já mudou de estado e não pode ser cancelada. Atualize a página.");
        }

        reserva.cancelar(agora);
        liberarObraSeReservada(reserva);

        return reservaMapper.paraResposta(reservaRepository.save(reserva));
    }

    private void expirar(Reserva reserva, LocalDateTime agora) {
        if (!reserva.getStatus().sujeitaExpiracao()) {
            return;
        }

        if (!reserva.estaExpiradaEm(agora)) {
            return;
        }

        reserva.expirar(agora);
        liberarObraSeReservada(reserva);
        reservaRepository.save(reserva);
    }

    private void liberarObraSeReservada(Reserva reserva) {
        Long bibliotecaId = reserva.getBiblioteca().getId();
        Obra obra = obraRepository.findByIdAndBibliotecaIdForUpdate(
                reserva.getObra().getId(),
                bibliotecaId)
                .orElseThrow(() -> new IllegalStateException(
                        "A obra vinculada à reserva não foi encontrada."));

        if (obra.getStatus() == StatusObra.RESERVADO) {
            ContextoCirculacao contexto = circulacaoAcervo.bloquearPorObra(obra);
            contexto.exemplar().liberarReserva();
            circulacaoAcervo.salvar(contexto.exemplar());
            obra.setStatus(StatusObra.DISPONIVEL);
            salvarStatusDaObra(obra);
        }
    }

    private void salvarStatusDaObra(Obra obra) {
        obraRepository.save(obra);
        estruturaAcervo.sincronizarStatusCom(obra);
    }

    private Usuario obterUsuarioAtivo(Long usuarioId) {
        validarId(usuarioId, "O usuário da reserva é obrigatório.");

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuário não encontrado."));

        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw new IllegalArgumentException("O usuário está inativo.");
        }

        vinculos.bloquearVinculoAtivo(usuario);
        return usuario;
    }

    private void validarId(Long id, String mensagem) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(mensagem);
        }
    }
}

package com.library.demo.engajamento.web;

import java.io.Serializable;
import java.time.Clock;
import java.time.Instant;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;
import com.library.demo.engajamento.aplicacao.ColetaEngajamentoService;
import com.library.demo.engajamento.aplicacao.EstadoColetaEngajamento;
import com.library.demo.engajamento.dominio.PaginaEngajamento;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** Mantém identidade e deduplicação das abas na sessão HTTP, sem conhecer SQL. */
@Component
public class RegistroNavegacaoEngajamento {
    private static final String VISITA = RegistroNavegacaoEngajamento.class.getName() + ".visita";
    private record Visita(String id, long usuario, Instant ultimaAtividade) implements Serializable {}
    private final ColetaEngajamentoService coleta;
    private final FachadaUsuarioAutenticado identidade;
    private final EstadoColetaEngajamento estado;
    private final Clock relogio;

    public RegistroNavegacaoEngajamento(ColetaEngajamentoService coleta, FachadaUsuarioAutenticado identidade,
            EstadoColetaEngajamento estado, Clock relogio) {
        this.coleta = coleta;
        this.identidade = identidade;
        this.estado = estado;
        this.relogio = relogio;
    }

    public boolean coletaHabilitada() { return coleta.habilitada(); }

    public Long conta(HttpServletRequest requisicao) {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        try {
            return identidade.localizar(autenticacao, requisicao).filter(u -> Boolean.TRUE.equals(u.getAtivo()))
                    .map(u -> u.getId()).orElse(null);
        } catch (DataAccessException | TransactionException erro) { estado.falha(relogio.instant()); return null; }
    }

    public void pagina(HttpServletRequest requisicao, PaginaEngajamento pagina, Long conta) {
        if (!coleta.disponivel()) return;
        if (conta == null) { coleta.paginaPublica(pagina); return; }
        try {
            var sessao = requisicao.getSession(false);
            if (sessao == null) return;
            synchronized (sessao) {
                if (!mesmaAutenticacao(sessao)) { coleta.paginaPublica(pagina); return; }
                var anterior = visita(sessao, conta);
                coleta.paginaAutenticada(pagina, conta, anterior == null ? "" : anterior.id()).ifPresent(id ->
                        sessao.setAttribute(VISITA, new Visita(id, conta,
                                anterior != null && anterior.id().equals(id) ? anterior.ultimaAtividade() : null)));
            }
        } catch (IllegalStateException sessaoEncerrada) { /* Logout simultâneo não altera a resposta já renderizada. */ }
    }

    public void reserva(HttpServletRequest requisicao) {
        if (!coleta.disponivel()) return;
        Long conta = conta(requisicao);
        if (conta == null) return;
        try {
            var sessao = requisicao.getSession(false);
            if (sessao == null) return;
            synchronized (sessao) {
                if (!mesmaAutenticacao(sessao)) return;
                var visita = visita(sessao, conta);
                if (visita != null) coleta.reserva(conta, visita.id());
            }
        } catch (IllegalStateException sessaoEncerrada) { /* A reserva já concluída não depende da telemetria. */ }
    }

    public boolean atividade(HttpServletRequest requisicao, long contaEsperada) {
        if (!coleta.habilitada()) return false;
        Long conta = conta(requisicao);
        if (conta == null || conta != contaEsperada) return false;
        try {
            var sessao = requisicao.getSession(false);
            if (sessao == null) return false;
            synchronized (sessao) {
                if (!mesmaAutenticacao(sessao)) return false;
                var visita = visita(sessao, conta);
                if (visita == null) return false;
                Instant agora = relogio.instant();
                // Sinais simultâneos das abas não precisam disputar a mesma linha no banco.
                if (visita.ultimaAtividade() != null && agora.isBefore(visita.ultimaAtividade().plusSeconds(25))) return true;
                var id = coleta.atividade(conta, visita.id());
                if (id.isEmpty()) return false;
                sessao.setAttribute(VISITA, new Visita(id.get(), conta, agora));
            }
        } catch (IllegalStateException sessaoEncerrada) { return false; }
        return true;
    }

    private boolean mesmaAutenticacao(HttpSession sessao) {
        var esperada = SecurityContextHolder.getContext().getAuthentication();
        var atual = sessao.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        if (!(atual instanceof SecurityContext contexto)) return false;
        var autenticacao = contexto.getAuthentication();
        return esperada != null && autenticacao != null && esperada.getName().equals(autenticacao.getName());
    }

    private Visita visita(HttpSession sessao, long usuario) {
        return sessao.getAttribute(VISITA) instanceof Visita visita && visita.usuario() == usuario ? visita : null;
    }
}

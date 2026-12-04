package com.library.demo.engajamento.persistencia;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.library.demo.engajamento.dominio.PaginaEngajamento;
import com.library.demo.engajamento.dominio.SessaoEngajamento;

/** Atualiza contadores e uma visita, sem diário de cliques nem filas em memória. */
@Repository
@Transactional(propagation = Propagation.REQUIRES_NEW, timeout = 4)
public class ColetaEngajamentoRepository {
    private final SqlAgregadosEngajamento sql;
    public ColetaEngajamentoRepository(SqlAgregadosEngajamento sql) { this.sql = sql; }

    public void paginaPublica(PaginaEngajamento pagina, Instant agora) {
        sql.pagina(hora(agora), pagina.codigo());
    }
    public String paginaAutenticada(PaginaEngajamento pagina, long usuario, String anterior, Instant agora) {
        sql.pagina(hora(agora), pagina.codigo());
        var sessao = obterOuCriar(usuario, anterior, agora);
        int etapa = sessao.etapaApos(pagina);
        boolean entrada = pagina.biblioteca() && !sessao.entrouBiblioteca();
        sql.jdbc().update("UPDATE engajamento_sessoes SET ultimo_sinal=?, etapa=?, entrou_biblioteca=? WHERE id=?",
                Timestamp.from(agora), etapa, entrada || sessao.entrouBiblioteca(), sessao.id());
        if (etapa != sessao.etapa() || entrada) {
            sql.uso(hora(sessao.inicio()), 0, 0, 0, etapa == 2 && sessao.etapa() == 1 ? 1 : 0,
                    etapa == 3 && sessao.etapa() == 2 ? 1 : 0, 0, entrada ? 1 : 0);
        }
        return sessao.id();
    }
    public String atividade(long usuario, String anterior, Instant agora) {
        var sessao = obterOuCriar(usuario, anterior, agora);
        Instant base = sessao.ultimaAtividade() == null ? sessao.ultimoSinal() : sessao.ultimaAtividade();
        if (agora.isBefore(base.plusSeconds(25))) {
            if (sessao.ultimaAtividade() == null) {
                // O primeiro sinal comprova presença recente, mas ainda não comprova um intervalo de uso.
                sql.jdbc().update("UPDATE engajamento_sessoes SET ultima_atividade=? WHERE id=?",
                        Timestamp.from(agora), sessao.id());
            }
            return sessao.id();
        }
        long credito = sessao.credito(agora);
        sql.jdbc().update("UPDATE engajamento_sessoes SET ultimo_sinal=?, ultima_atividade=?, segundos=segundos+? WHERE id=?",
                Timestamp.from(agora), Timestamp.from(agora), credito, sessao.id());
        if (credito > 0) sql.uso(hora(sessao.inicio()), 0, sessao.segundos() == 0 ? 1 : 0, credito, 0, 0, 0, 0);
        return sessao.id();
    }
    public void reserva(long usuario, String anterior, Instant agora) {
        var sessoes = localizar(usuario, anterior);
        if (sessoes.isEmpty()) return;
        var sessao = sessoes.getFirst();
        if (sessao.expirada(agora) || sessao.etapa() != 3) return;
        sql.jdbc().update("UPDATE engajamento_sessoes SET etapa=4, ultimo_sinal=? WHERE id=?",
                Timestamp.from(agora), sessao.id());
        sql.uso(hora(sessao.inicio()), 0, 0, 0, 0, 0, 1, 0);
    }
    private SessaoEngajamento obterOuCriar(long usuario, String anterior, Instant agora) {
        var sessoes = localizar(usuario, anterior);
        if (!sessoes.isEmpty() && !sessoes.getFirst().expirada(agora)) return sessoes.getFirst();
        String id = UUID.randomUUID().toString();
        sql.jdbc().update("INSERT INTO engajamento_sessoes(id,usuario_id,inicio,ultimo_sinal) VALUES (?,?,?,?)",
                id, usuario, Timestamp.from(agora), Timestamp.from(agora));
        sql.uso(hora(agora), 1, 0, 0, 0, 0, 0, 0);
        return new SessaoEngajamento(id, usuario, agora, agora, null, 0, 1, false);
    }
    private List<SessaoEngajamento> localizar(long usuario, String id) {
        return sql.jdbc().query("SELECT id,inicio,ultimo_sinal,ultima_atividade,segundos,etapa,entrou_biblioteca FROM engajamento_sessoes WHERE id=? AND usuario_id=? FOR UPDATE", (r, n) -> {
            var atividade = r.getTimestamp("ultima_atividade");
            return new SessaoEngajamento(r.getString("id"), usuario, r.getTimestamp("inicio").toInstant(),
                    r.getTimestamp("ultimo_sinal").toInstant(), atividade == null ? null : atividade.toInstant(),
                    r.getLong("segundos"), r.getInt("etapa"), r.getBoolean("entrou_biblioteca"));
        }, id, usuario);
    }
    public static Instant hora(Instant instante) { return instante.truncatedTo(ChronoUnit.HOURS); }
}

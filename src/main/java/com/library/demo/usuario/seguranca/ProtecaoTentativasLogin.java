package com.library.demo.usuario.seguranca;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.library.demo.configuracao.PropriedadesProtecaoLogin;

/** Rate limiter local, limitado em memória e sem bloqueio permanente. */
@Service
public class ProtecaoTentativasLogin {

    private final PropriedadesProtecaoLogin propriedades;
    private final Clock relogio;
    private final Map<String, EstadoTentativas> porContaOrigem =
            new ConcurrentHashMap<>();
    private final Map<String, EstadoTentativas> porOrigem =
            new ConcurrentHashMap<>();

    public ProtecaoTentativasLogin(
            PropriedadesProtecaoLogin propriedades,
            Clock relogio) {
        this.propriedades = propriedades;
        this.relogio = relogio;
    }

    public Decisao verificar(String conta, String origem) {
        Instant agora = relogio.instant();
        EstadoTentativas estadoConta = porContaOrigem.get(
                chaveContaOrigem(conta, origem));
        EstadoTentativas estadoOrigem = porOrigem.get(chaveOrigem(origem));
        Instant bloqueadoAte = maisDistante(
                bloqueioAtivo(estadoConta, agora),
                bloqueioAtivo(estadoOrigem, agora));
        if (bloqueadoAte == null) {
            return new Decisao(false, 0);
        }

        long milissegundos = Math.max(
                1,
                Duration.between(agora, bloqueadoAte).toMillis());
        long segundos = Math.max(1, (milissegundos + 999) / 1_000);
        return new Decisao(true, segundos);
    }

    public RegistroFalha registrarFalha(String conta, String origem) {
        Instant agora = relogio.instant();
        limitarMemoria(porContaOrigem, agora);
        limitarMemoria(porOrigem, agora);

        Atualizacao contaAtualizada = atualizar(
                porContaOrigem,
                chaveContaOrigem(conta, origem),
                propriedades.getMaxFalhasContaOrigem(),
                agora);
        Atualizacao origemAtualizada = atualizar(
                porOrigem,
                chaveOrigem(origem),
                propriedades.getMaxFalhasOrigem(),
                agora);

        Decisao decisao = verificar(conta, origem);
        return new RegistroFalha(
                decisao.bloqueada(),
                decisao.segundosRestantes(),
                contaAtualizada.bloqueioIniciado()
                        || origemAtualizada.bloqueioIniciado());
    }

    public void registrarSucesso(String conta, String origem) {
        porContaOrigem.remove(chaveContaOrigem(conta, origem));
    }

    private Atualizacao atualizar(
            Map<String, EstadoTentativas> estados,
            String chave,
            int limite,
            Instant agora) {
        boolean[] iniciouBloqueio = { false };
        estados.compute(chave, (ignorada, anterior) -> {
            EstadoTentativas base = anterior;
            if (base == null || janelaExpirada(base, agora)) {
                base = new EstadoTentativas(0, agora, null, agora);
            }
            int falhas = base.falhas() + 1;
            Instant bloqueadoAte = base.bloqueadoAte();
            if (falhas >= limite
                    && (bloqueadoAte == null || !bloqueadoAte.isAfter(agora))) {
                bloqueadoAte = agora.plus(propriedades.getBloqueio());
                iniciouBloqueio[0] = true;
            }
            return new EstadoTentativas(
                    falhas,
                    base.inicioJanela(),
                    bloqueadoAte,
                    agora);
        });
        return new Atualizacao(iniciouBloqueio[0]);
    }

    private void limitarMemoria(
            Map<String, EstadoTentativas> estados,
            Instant agora) {
        if (estados.size() < propriedades.getMaxEntradas()) {
            return;
        }
        estados.entrySet().removeIf(entrada -> expirado(entrada.getValue(), agora));
        if (estados.size() < propriedades.getMaxEntradas()) {
            return;
        }
        estados.entrySet().stream()
                .min(Comparator.comparing(
                        entrada -> entrada.getValue().ultimoAcesso()))
                .map(Map.Entry::getKey)
                .ifPresent(estados::remove);
    }

    private boolean expirado(EstadoTentativas estado, Instant agora) {
        return janelaExpirada(estado, agora)
                && bloqueioAtivo(estado, agora) == null;
    }

    private boolean janelaExpirada(EstadoTentativas estado, Instant agora) {
        return !estado.inicioJanela().plus(propriedades.getJanela()).isAfter(agora);
    }

    private Instant bloqueioAtivo(EstadoTentativas estado, Instant agora) {
        if (estado == null || estado.bloqueadoAte() == null
                || !estado.bloqueadoAte().isAfter(agora)) {
            return null;
        }
        return estado.bloqueadoAte();
    }

    private Instant maisDistante(Instant primeiro, Instant segundo) {
        if (primeiro == null) return segundo;
        if (segundo == null) return primeiro;
        return primeiro.isAfter(segundo) ? primeiro : segundo;
    }

    private String chaveContaOrigem(String conta, String origem) {
        return IdentificadorSeguranca.hash(
                "conta-origem",
                IdentificadorSeguranca.conta(conta) + "\0" + origem);
    }

    private String chaveOrigem(String origem) {
        return IdentificadorSeguranca.hash("origem", origem);
    }

    private record EstadoTentativas(
            int falhas,
            Instant inicioJanela,
            Instant bloqueadoAte,
            Instant ultimoAcesso) {
    }

    private record Atualizacao(boolean bloqueioIniciado) {
    }

    public record Decisao(boolean bloqueada, long segundosRestantes) {
    }

    public record RegistroFalha(
            boolean bloqueada,
            long segundosRestantes,
            boolean bloqueioIniciado) {
    }
}

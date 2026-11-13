package com.library.demo.biblioteca.persistencia;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;

import org.springframework.stereotype.Repository;

import com.library.demo.biblioteca.dominio.ResumoPortal;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.reserva.dominio.StatusReserva;

import jakarta.persistence.EntityManager;

/** Seis consultas agregadas, sem carregar listas de contas ou histórico em memória. */
@Repository
public class ConsultaRelatorioPortal {
    private final EntityManager entidades;

    public ConsultaRelatorioPortal(EntityManager entidades) {
        this.entidades = entidades;
    }

    public ResumoPortal consultar(YearMonth mes, LocalDate hoje, LocalDateTime agora) {
        var inicio = mes.atDay(1);
        var fim = mes.plusMonths(1).atDay(1);
        Object[] contas = entidades.createQuery("""
                select count(u), sum(case when u.ativo = true then 1 else 0 end),
                  sum(case when u.criadoEm >= :inicio and u.criadoEm < :fim then 1 else 0 end)
                from Usuario u
                """, Object[].class).setParameter("inicio", inicio.atStartOfDay())
                .setParameter("fim", fim.atStartOfDay()).getSingleResult();
        Object[] bibliotecas = entidades.createQuery("""
                select count(b), sum(case when b.ativa = true then 1 else 0 end),
                  sum(case when b.ativa = true and b.visibilidade = :publica then 1 else 0 end),
                  sum(case when b.ativa = true and b.visibilidade = :privada then 1 else 0 end)
                from Biblioteca b
                """, Object[].class).setParameter("publica", VisibilidadeBiblioteca.PUBLICA)
                .setParameter("privada", VisibilidadeBiblioteca.PRIVADA).getSingleResult();
        Object[] vinculos = entidades.createQuery("""
                select count(v), sum(case when v.ativo = true then 1 else 0 end)
                from VinculoUsuarioBiblioteca v
                """, Object[].class).getSingleResult();
        Object[] emprestimos = entidades.createQuery("""
                select sum(case when e.status = :ativo then 1 else 0 end),
                  sum(case when e.status = :ativo and e.dataDevolucaoPrevista < :hoje then 1 else 0 end),
                  sum(case when e.dataEmprestimo >= :inicio and e.dataEmprestimo < :fim then 1 else 0 end),
                  sum(case when e.status = :devolvido and e.dataDevolucaoReal >= :inicio
                    and e.dataDevolucaoReal < :fim then 1 else 0 end)
                from Emprestimo e
                """, Object[].class).setParameter("ativo", StatusEmprestimo.ATIVO)
                .setParameter("devolvido", StatusEmprestimo.DEVOLVIDO).setParameter("hoje", hoje)
                .setParameter("inicio", inicio).setParameter("fim", fim).getSingleResult();
        Object[] reservas = entidades.createQuery("""
                select sum(case when r.status = :pendente then 1 else 0 end),
                  sum(case when r.status = :aprovada then 1 else 0 end),
                  sum(case when r.criadoEm >= :inicio and r.criadoEm < :fim then 1 else 0 end)
                from Reserva r
                """, Object[].class).setParameter("pendente", StatusReserva.PENDENTE)
                .setParameter("aprovada", StatusReserva.APROVADA)
                .setParameter("inicio", inicio.atStartOfDay()).setParameter("fim", fim.atStartOfDay())
                .getSingleResult();
        return new ResumoPortal(mes, agora,
                numero(contas[0]), numero(contas[1]), numero(contas[2]),
                numero(bibliotecas[0]), numero(bibliotecas[1]), numero(bibliotecas[2]), numero(bibliotecas[3]),
                numero(vinculos[0]), numero(vinculos[1]),
                numero(emprestimos[0]), numero(emprestimos[1]), numero(emprestimos[2]), numero(emprestimos[3]),
                numero(reservas[0]), numero(reservas[1]), numero(reservas[2]), evolucao(mes));
    }

    private java.util.List<ResumoPortal.CadastroMensal> evolucao(YearMonth mes) {
        var linhas = entidades.createQuery("""
                select year(u.criadoEm), month(u.criadoEm), count(u)
                from Usuario u where u.criadoEm >= :inicio and u.criadoEm < :fim
                group by year(u.criadoEm), month(u.criadoEm)
                """, Object[].class)
                .setParameter("inicio", mes.minusMonths(5).atDay(1).atStartOfDay())
                .setParameter("fim", mes.plusMonths(1).atDay(1).atStartOfDay()).getResultList();
        var contagens = new java.util.HashMap<YearMonth, Long>();
        for (var linha : linhas) {
            contagens.put(YearMonth.of(((Number) linha[0]).intValue(), ((Number) linha[1]).intValue()),
                    numero(linha[2]));
        }
        var serie = new ArrayList<ResumoPortal.CadastroMensal>();
        for (int i = 5; i >= 0; i--) {
            var periodo = mes.minusMonths(i);
            serie.add(new ResumoPortal.CadastroMensal(periodo.toString(),
                    contagens.getOrDefault(periodo, 0L)));
        }
        return java.util.List.copyOf(serie);
    }

    private static long numero(Object valor) {
        return valor == null ? 0L : ((Number) valor).longValue();
    }
}

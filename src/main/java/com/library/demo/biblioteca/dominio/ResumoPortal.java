package com.library.demo.biblioteca.dominio;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/** Somente totais agregados; não inclui identidades ou dados operacionais individuais. */
public record ResumoPortal(
        YearMonth mes, LocalDateTime geradoEm,
        long contas, long contasAtivas, long novasContas,
        long bibliotecas, long bibliotecasAtivas, long publicasAtivas, long privadasAtivas,
        long vinculos, long vinculosAtivos,
        long emprestimosAtivos, long emprestimosAtrasados,
        long emprestimosNoMes, long devolucoesNoMes,
        long reservasPendentes, long reservasAprovadas, long reservasNoMes,
        List<CadastroMensal> evolucaoCadastros) {
    public record CadastroMensal(String mes, long quantidade) { }
}

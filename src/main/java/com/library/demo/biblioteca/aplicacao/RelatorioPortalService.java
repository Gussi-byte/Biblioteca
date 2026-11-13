package com.library.demo.biblioteca.aplicacao;

import java.time.LocalDateTime;
import java.time.YearMonth;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.dominio.ResumoPortal;
import com.library.demo.biblioteca.persistencia.ConsultaRelatorioPortal;

@Service
public class RelatorioPortalService {
    private final ConsultaRelatorioPortal consulta;

    public RelatorioPortalService(ConsultaRelatorioPortal consulta) {
        this.consulta = consulta;
    }

    @Transactional(readOnly = true)
    public ResumoPortal consultar(String competencia) {
        var agora = LocalDateTime.now();
        YearMonth mes;
        try {
            mes = competencia == null ? YearMonth.from(agora) : YearMonth.parse(competencia);
        } catch (java.time.format.DateTimeParseException erro) {
            throw new IllegalArgumentException("Informe o mês no formato AAAA-MM.");
        }
        if (mes.getYear() < 2000 || mes.isAfter(YearMonth.from(agora))) {
            throw new IllegalArgumentException("Escolha um mês entre 2000 e o mês atual.");
        }
        return consulta.consultar(mes, agora.toLocalDate(), agora);
    }
}

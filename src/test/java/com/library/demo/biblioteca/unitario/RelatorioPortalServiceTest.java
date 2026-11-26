package com.library.demo.biblioteca.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.library.demo.biblioteca.aplicacao.RelatorioPortalService;
import com.library.demo.biblioteca.persistencia.ConsultaRelatorioPortal;

/** Confere a validação do mês e o encaminhamento das consultas agregadas do relatório. */
class RelatorioPortalServiceTest {
    @Test
    void mesInvalidoDeveSerRejeitadoAntesDeConsultarPersistencia() {
        var consulta = mock(ConsultaRelatorioPortal.class);
        var servico = new RelatorioPortalService(consulta);
        for (var mes : List.of("invalido", "2020-13", "1999-12", "9999-01")) {
            assertThrows(IllegalArgumentException.class, () -> servico.consultar(mes));
        }
        verifyNoInteractions(consulta);
    }

    @Test
    void mesValidoDeveSerEncaminhadoParaConsultaAgregada() {
        var consulta = mock(ConsultaRelatorioPortal.class);
        var servico = new RelatorioPortalService(consulta);

        servico.consultar("2020-02");

        verify(consulta).consultar(eq(YearMonth.of(2020, 2)), any(), any());
        verifyNoMoreInteractions(consulta);
    }
}

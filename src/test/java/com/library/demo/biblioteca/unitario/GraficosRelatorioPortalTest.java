package com.library.demo.biblioteca.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.library.demo.biblioteca.aplicacao.dto.GraficosRelatorioPortal;
import com.library.demo.biblioteca.dominio.ResumoPortal;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

/** Confere cálculos dos gráficos, séries vazias e validação da autorização do portal. */
class GraficosRelatorioPortalTest {
    @Test
    void percentuaisDevemUsarBaseCorretaArredondarETratarZero() {
        assertEquals(new BigDecimal("33.3"), GraficosRelatorioPortal.percentual(1, 3));
        assertEquals(new BigDecimal("66.7"), GraficosRelatorioPortal.percentual(2, 3));
        assertEquals(new BigDecimal("0.0"), GraficosRelatorioPortal.percentual(0, 0));
    }

    @Test
    void serieVaziaDeveTerEscalaSeguraSemDivisaoPorZero() {
        var resumo = new ResumoPortal(YearMonth.of(2020, 2), LocalDateTime.of(2020, 3, 1, 0, 0),
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                List.of(new ResumoPortal.CadastroMensal("2020-02", 0)));
        var grafico = GraficosRelatorioPortal.de(resumo);
        assertEquals(1, grafico.maximo());
        assertEquals("40,190", grafico.pontos());
        assertEquals(new BigDecimal("0.0"), grafico.publicasPercentual());
    }

    @Test
    void acessoDeveSerFechadoPorPadraoERejeitarIdsInvalidos() {
        var contas = mock(FachadaUsuarioAutenticado.class);
        assertFalse(new AcessoAdministrativoPortal(contas, "").permitido(
                (org.springframework.security.core.Authentication) null));
        verifyNoInteractions(contas);
        assertThrows(IllegalArgumentException.class, () -> new AcessoAdministrativoPortal(contas, "-1"));
        assertThrows(NumberFormatException.class, () -> new AcessoAdministrativoPortal(contas, "admin"));
    }
}

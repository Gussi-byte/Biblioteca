package com.library.demo.compartilhado.unitario;

import static org.junit.jupiter.api.Assertions.*;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import com.library.demo.compartilhado.web.DiagnosticoConflitoDados;

/** Só diagnósticos previamente definidos podem sair da cadeia privada de exceções. */
class DiagnosticoConflitoDadosTest {
    @ParameterizedTest
    @CsvSource({"23514,VERIFICACAO", "23505,CHAVE_UNICA", "23503,REFERENCIA",
        "23502,CAMPO_OBRIGATORIO", "22001,TAMANHO", "22003,INTERVALO", "22P02,FORMATO",
        "40001,SERIALIZACAO", "40P01,DEADLOCK", "55P03,BLOQUEIO", "23513,VERIFICACAO_H2"})
    void classificaApenasEstadosConhecidosSemCopiarTextoPrivado(String estado, String esperado) {
        var causa = new SQLException("SELECT segredo; password=nao-expor", estado);
        var erro = new org.springframework.dao.DataIntegrityViolationException("email=nao-expor", causa);
        var diagnostico = DiagnosticoConflitoDados.classificar(erro);
        assertEquals(DiagnosticoConflitoDados.valueOf(esperado), diagnostico);
        assertTrue(diagnostico.descricao().contains(estado));
        assertFalse(diagnostico.descricao().contains("SELECT"));
        assertFalse(diagnostico.descricao().contains("nao-expor"));
    }
    @Test void estadoDesconhecidoENuloNaoSaoExpostos() {
        for (String estado : new String[]{null, "senha-secreta", "ABCDE"}) {
            assertEquals(DiagnosticoConflitoDados.NAO_CLASSIFICADO,
                    DiagnosticoConflitoDados.classificar(new SQLException("segredo", estado)));
        }
        assertEquals(DiagnosticoConflitoDados.NAO_CLASSIFICADO, DiagnosticoConflitoDados.classificar(null));
    }
    @Test void percorreExcecaoJdbcEncadeadaSemLerSuaMensagem() {
        var principal = new SQLException("segredo", "00000");
        principal.setNextException(new SQLException("nao-expor", "23514"));
        assertEquals(DiagnosticoConflitoDados.VERIFICACAO, DiagnosticoConflitoDados.classificar(principal));
    }
    @Test void ciclosEEncadeamentoLongoNaoPrendemOAtendimentoHttp() {
        var a = new RuntimeException("a");
        var b = new RuntimeException("b", a);
        a.initCause(b);
        assertEquals(DiagnosticoConflitoDados.NAO_CLASSIFICADO, DiagnosticoConflitoDados.classificar(a));
        Throwable longo = new SQLException("segredo", "23514");
        for (int i = 0; i < 30; i++) longo = new RuntimeException("segredo", longo);
        assertEquals(DiagnosticoConflitoDados.NAO_CLASSIFICADO, DiagnosticoConflitoDados.classificar(longo));
    }
    @Test void concorrenciaSemSqlStateTemClassificacaoPropria() {
        assertEquals(DiagnosticoConflitoDados.OTIMISTA, DiagnosticoConflitoDados.classificar(
                new org.springframework.dao.OptimisticLockingFailureException("segredo")));
        assertEquals(DiagnosticoConflitoDados.PESSIMISTA, DiagnosticoConflitoDados.classificar(
                new org.springframework.dao.PessimisticLockingFailureException("segredo")));
    }
}

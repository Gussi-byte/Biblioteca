package com.library.demo.reserva.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.reserva.aplicacao.ReservaMapper;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.usuario.dominio.Usuario;

/** Confere a conversão de reservas para as respostas da API. */
class ReservaMapperTest {

    private static final Instant INSTANTE_ATUAL = Instant.parse("2026-10-08T15:00:00Z");
    private static final LocalDateTime AGORA = LocalDateTime.ofInstant(INSTANTE_ATUAL, ZoneOffset.UTC);

    private ReservaMapper mapper;

    @BeforeEach
    void configurar() {
        mapper = new ReservaMapper(
                Clock.fixed(INSTANTE_ATUAL, ZoneOffset.UTC));
    }

    @Test
    void reservaPendenteNaoDeveExporPrazoDeRetirada() {
        var resposta = mapper.paraResposta(reservaPendente());

        assertEquals(StatusReserva.PENDENTE, resposta.status());
        assertNull(resposta.diasRestantes());
        assertTrue(resposta.podeCancelar());
        assertEquals("Autor não informado", resposta.obra().autor());
    }

    @Test
    void deveArredondarFracaoDeDiaParaCima() {
        Reserva reserva = reservaPendente();
        reserva.aprovar(
                AGORA.minusHours(1),
                AGORA.plusDays(1).plusSeconds(1));

        var resposta = mapper.paraResposta(reserva);

        assertEquals(2L, resposta.diasRestantes());
    }

    @Test
    void deveRetornarZeroQuandoPrazoAtingirOInstanteAtual() {
        Reserva reserva = reservaPendente();
        reserva.aprovar(AGORA.minusHours(1), AGORA);

        var resposta = mapper.paraResposta(reserva);

        assertEquals(0L, resposta.diasRestantes());
    }

    private Reserva reservaPendente() {
        Obra obra = new Obra();
        obra.setId(1L);
        obra.setTitulo("Dom Casmurro");
        Biblioteca biblioteca = mock(Biblioteca.class);
        obra.associarBiblioteca(biblioteca);

        Usuario usuario = new Usuario();
        usuario.setId(2L);
        usuario.setNomeUsuario("Leitor");
        usuario.setEmail("leitor@example.com");

        return Reserva.builder()
                .obra(obra)
                .registroAcervo(registro(obra, biblioteca))
                .usuario(usuario)
                .criadoEm(AGORA.minusDays(1))
                .build();
    }

    private RegistroAcervo registro(Obra obra, Biblioteca biblioteca) {
        RegistroAcervo registro = mock(RegistroAcervo.class);
        when(registro.getBiblioteca()).thenReturn(biblioteca);
        when(registro.getObraLegada()).thenReturn(obra);
        return registro;
    }
}

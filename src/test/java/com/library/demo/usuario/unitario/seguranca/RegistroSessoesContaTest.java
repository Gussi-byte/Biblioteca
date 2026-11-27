package com.library.demo.usuario.unitario.seguranca;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;

import com.library.demo.configuracao.PropriedadesSessoes;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.usuario.seguranca.RegistroSessoesConta;

/** Confere o limite de sessões por conta, inclusive em logins simultâneos. */
class RegistroSessoesContaTest {
    @Test
    void localGoogleERolesDiferentesContamComoAMesmaConta() {
        var usuarios = mock(UsuarioRepository.class);
        var usuario = new Usuario();
        usuario.setId(7L);
        usuario.setAtivo(true);
        when(usuarios.findByIdentidade("teste@biblioteca.test")).thenReturn(Optional.of(usuario));
        when(usuarios.findByIdentidade("google-sub")).thenReturn(Optional.of(usuario));
        var registro = new RegistroSessoesConta(usuarios, new PropriedadesSessoes());
        registro.registerNewSession("local",
                User.withUsername("teste@biblioteca.test").password("nao-usada").roles("PORTAL").build());
        registro.registerNewSession("admin",
                User.withUsername("teste@biblioteca.test").password("nao-usada").roles("ADMINISTRADOR").build());
        var token = new OidcIdToken("token-sintetico", Instant.now(), Instant.now().plusSeconds(60),
                Map.of("sub", "google-sub"));
        registro.registerNewSession("google", new DefaultOidcUser(List.of(), token));
        assertEquals(3, registro.getAllSessions(7L, false).size());
        assertEquals(List.of(7L), registro.getAllPrincipals());
    }

    @Test
    void loginsRealmenteParalelosNuncaDeixamMaisDeTresSessoesAtivas() throws Exception {
        var registro = new RegistroSessoesConta(mock(UsuarioRepository.class), new PropriedadesSessoes());
        var iniciar = new CountDownLatch(1);
        try (var tarefas = Executors.newFixedThreadPool(8)) {
            var resultados = java.util.stream.IntStream.range(0, 8).mapToObj(i -> tarefas.submit(() -> {
                iniciar.await();
                registro.registerNewSession("sessao-" + i, 7L);
                return true;
            })).toList();
            iniciar.countDown();
            for (var resultado : resultados)
                assertTrue(resultado.get(10, TimeUnit.SECONDS));
        }
        assertEquals(3, registro.getAllSessions(7L, false).size());
        assertEquals(8, registro.getAllSessions(7L, true).size());
        registro.registerNewSession("outra-conta", 8L);
        assertEquals(1, registro.getAllSessions(8L, false).size());
        for (var sessao : registro.getAllSessions(7L, true))
            registro.removeSessionInformation(sessao.getSessionId());
        assertFalse(registro.getAllPrincipals().contains(7L));
    }

    @Test
    void limiteInvalidoNaoInicializaConfiguracao() {
        var propriedades = new PropriedadesSessoes();
        assertThrows(IllegalArgumentException.class, () -> propriedades.setMaximoPorConta(0));
        assertThrows(IllegalArgumentException.class, () -> propriedades.setMaximoPorConta(11));
        assertEquals(3, propriedades.getMaximoPorConta());
    }
}

package com.library.demo.usuario.unitario.seguranca;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.mock.web.MockHttpServletRequest;
import com.library.demo.usuario.aplicacao.PreferenciaTemaPortalService;

import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import com.library.demo.usuario.web.AtributosGlobaisUsuario;

/**
 * Confere atributos globais e autorização sem conceder privilégios a partir de
 * cargos locais.
 */
class AtributosGlobaisUsuarioTest {
    @Test
    void aparenciaNaoDeveAdicionarConsultaEmBibliotecasOuEndpointsDeLogs() {
        var identidade = mock(FachadaUsuarioAutenticado.class);
        var temas = mock(PreferenciaTemaPortalService.class);
        var atributos = new AtributosGlobaisUsuario(identidade, new AcessoAdministrativoPortal(identidade, ""), temas);
        var auth = new TestingAuthenticationToken("conta", null, "ROLE_PORTAL");
        var conta = new Usuario();
        conta.setId(7L);
        conta.setAtivo(true);
        when(identidade.localizar(auth)).thenReturn(Optional.of(conta));
        for (String rota : java.util.List.of("/inicio", "/acervo", "/api/usuarios/me/tema-portal",
                "/portal/administracao/logs/serie")) {
            atributos.adicionarAtributos(auth, new ExtendedModelMap(), new MockHttpServletRequest("GET", rota));
        }
        verifyNoInteractions(temas);
    }

    @Test
    void deveResolverContaUmaVezEReutilizarNaAutorizacaoGlobal() {
        var identidade = mock(FachadaUsuarioAutenticado.class);
        var acesso = new AcessoAdministrativoPortal(identidade, "7");
        var temas = mock(PreferenciaTemaPortalService.class);
        var atributos = new AtributosGlobaisUsuario(identidade, acesso, temas);
        var autenticacao = new TestingAuthenticationToken("conta", null, "ROLE_PORTAL");
        var conta = new Usuario();
        conta.setId(7L);
        conta.setAtivo(true);
        var modelo = new ExtendedModelMap();
        when(identidade.localizar(autenticacao)).thenReturn(Optional.of(conta));

        atributos.adicionarAtributos(autenticacao, modelo, new MockHttpServletRequest("GET", "/portal"));

        assertSame(conta, modelo.get("usuarioLogado"));
        assertEquals(true, modelo.get("administradorPortal"));
        verify(identidade, times(1)).localizar(autenticacao);
        verifyNoMoreInteractions(identidade);
    }

    @Test
    void cargoLocalOuContaDesativadaNaoDevemConcederAcessoGlobal() {
        var identidade = mock(FachadaUsuarioAutenticado.class);
        var atributos = new AtributosGlobaisUsuario(identidade,
                new AcessoAdministrativoPortal(identidade, "7"), mock(PreferenciaTemaPortalService.class));
        var autenticacao = new TestingAuthenticationToken("conta", null, "ROLE_ADMINISTRADOR");
        var conta = new Usuario();
        conta.setId(8L);
        conta.setAtivo(true);
        conta.setPerfil(PerfilUsuario.ADMINISTRADOR);
        when(identidade.localizar(autenticacao)).thenReturn(Optional.of(conta));

        var modelo = new ExtendedModelMap();
        atributos.adicionarAtributos(autenticacao, modelo, new MockHttpServletRequest("GET", "/portal"));
        assertEquals(false, modelo.get("administradorPortal"));

        conta.setId(7L);
        conta.setAtivo(false);
        atributos.adicionarAtributos(autenticacao, modelo, new MockHttpServletRequest("GET", "/portal"));
        assertEquals(false, modelo.get("administradorPortal"));
    }

    /** A página nova acompanha a aparência da conta nas demais telas do portal. */
    @Test
    void formularioDeBibliotecaDeveReceberTemaDaContaAtiva() {
        var identidade = mock(FachadaUsuarioAutenticado.class);
        var temas = mock(PreferenciaTemaPortalService.class);
        var auth = new TestingAuthenticationToken("conta", null, "ROLE_PORTAL");
        var conta = new Usuario();
        conta.setId(7L);
        conta.setAtivo(true);
        when(identidade.localizar(auth)).thenReturn(Optional.of(conta));
        when(temas.consultar(conta)).thenReturn("dark");
        var modelo = new ExtendedModelMap();
        new AtributosGlobaisUsuario(identidade, new AcessoAdministrativoPortal(identidade, ""), temas)
                .adicionarAtributos(auth, modelo, new MockHttpServletRequest("GET", "/portal/bibliotecas/criar"));
        assertEquals("dark", modelo.get("temaPortalConta"));
        verify(temas).consultar(conta);
    }

    @Test
    void visitanteNaoDeveReceberAcessoAdministrativo() {
        var identidade = mock(FachadaUsuarioAutenticado.class);
        when(identidade.localizar(null)).thenReturn(Optional.empty());
        var atributos = new AtributosGlobaisUsuario(identidade,
                new AcessoAdministrativoPortal(identidade, "7"), mock(PreferenciaTemaPortalService.class));
        var modelo = new ExtendedModelMap();

        atributos.adicionarAtributos(null, modelo, new MockHttpServletRequest("GET", "/portal"));

        assertNull(modelo.get("usuarioLogado"));
        assertEquals(false, modelo.get("administradorPortal"));
        verify(identidade, times(1)).localizar(null);
        verifyNoMoreInteractions(identidade);
    }
}

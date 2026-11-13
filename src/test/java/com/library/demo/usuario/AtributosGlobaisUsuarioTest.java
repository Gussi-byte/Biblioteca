package com.library.demo.usuario;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.ui.ExtendedModelMap;

import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import com.library.demo.usuario.web.AtributosGlobaisUsuario;

class AtributosGlobaisUsuarioTest {
    @Test
    void deveResolverContaUmaVezEReutilizarNaAutorizacaoGlobal() {
        var identidade = mock(FachadaUsuarioAutenticado.class);
        var acesso = new AcessoAdministrativoPortal(identidade, "7");
        var atributos = new AtributosGlobaisUsuario(identidade, acesso);
        var autenticacao = new TestingAuthenticationToken("conta", null, "ROLE_PORTAL");
        var conta = new Usuario();
        conta.setId(7L);
        conta.setAtivo(true);
        var modelo = new ExtendedModelMap();
        when(identidade.localizar(autenticacao)).thenReturn(Optional.of(conta));

        atributos.adicionarAtributos(autenticacao, modelo);

        assertSame(conta, modelo.get("usuarioLogado"));
        assertEquals(true, modelo.get("administradorPortal"));
        verify(identidade, times(1)).localizar(autenticacao);
        verifyNoMoreInteractions(identidade);
    }

    @Test
    void cargoLocalOuContaDesativadaNaoDevemConcederAcessoGlobal() {
        var identidade = mock(FachadaUsuarioAutenticado.class);
        var atributos = new AtributosGlobaisUsuario(identidade,
                new AcessoAdministrativoPortal(identidade, "7"));
        var autenticacao = new TestingAuthenticationToken("conta", null, "ROLE_ADMINISTRADOR");
        var conta = new Usuario();
        conta.setId(8L);
        conta.setAtivo(true);
        conta.setPerfil(PerfilUsuario.ADMINISTRADOR);
        when(identidade.localizar(autenticacao)).thenReturn(Optional.of(conta));

        var modelo = new ExtendedModelMap();
        atributos.adicionarAtributos(autenticacao, modelo);
        assertEquals(false, modelo.get("administradorPortal"));

        conta.setId(7L);
        conta.setAtivo(false);
        atributos.adicionarAtributos(autenticacao, modelo);
        assertEquals(false, modelo.get("administradorPortal"));
    }

    @Test
    void visitanteNaoDeveReceberAcessoAdministrativo() {
        var identidade = mock(FachadaUsuarioAutenticado.class);
        when(identidade.localizar(null)).thenReturn(Optional.empty());
        var atributos = new AtributosGlobaisUsuario(identidade,
                new AcessoAdministrativoPortal(identidade, "7"));
        var modelo = new ExtendedModelMap();

        atributos.adicionarAtributos(null, modelo);

        assertNull(modelo.get("usuarioLogado"));
        assertEquals(false, modelo.get("administradorPortal"));
        verify(identidade, times(1)).localizar(null);
        verifyNoMoreInteractions(identidade);
    }
}

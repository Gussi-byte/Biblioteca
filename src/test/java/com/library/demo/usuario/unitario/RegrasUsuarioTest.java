package com.library.demo.usuario.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.library.demo.usuario.dominio.RegrasUsuario;

/** Confere a normalização e os limites de validação dos dados de cadastro. */
class RegrasUsuarioTest {

        @Test
        void deveNormalizarDadosRecebidosPorFluxosDiferentes() {
                String controleNulo = Character.toString(0);
                assertEquals("Maria da Silva",
                                RegrasUsuario.normalizarNome("  Maria   da Silva  "));
                assertEquals("maria@example.com",
                                RegrasUsuario.normalizarEmail(" Maria@Example.com "));
                assertEquals("+5564912345678",
                                RegrasUsuario.normalizarTelefone("(64) 91234-5678"));
                assertEquals("+556433334444",
                                RegrasUsuario.normalizarTelefone("+55 64 3333-4444"));
                assertNull(RegrasUsuario.normalizarTelefone("  "));
                assertEquals("Nome externo",
                                RegrasUsuario.sanitizarNomeExterno(
                                                "<Nome>" + controleNulo + " externo"));
        }

        @Test
        void deveValidarLimitesTecnicosDoCadastro() {
                String controleNulo = Character.toString(0);
                assertTrue(RegrasUsuario.emailValido("leitor@example.com"));
                assertFalse(RegrasUsuario.emailValido("email-sem-dominio"));
                assertTrue(RegrasUsuario.nomeValido("D'Ávila-Santos"));
                assertFalse(RegrasUsuario.nomeValido("<script>alert(1)</script>"));
                assertFalse(RegrasUsuario.nomeValido(
                                "Nome" + controleNulo + "Oculto"));
                assertTrue(RegrasUsuario.telefoneValido("(64) 3333-4444"));
                assertTrue(RegrasUsuario.telefoneValido("+55 64 91234-5678"));
                assertFalse(RegrasUsuario.telefoneValido("1234"));
                assertFalse(RegrasUsuario.telefoneValido("(00) 99999-9999"));
                assertTrue(RegrasUsuario.senhaCompativelComBcrypt("senha-segura"));
                assertFalse(RegrasUsuario.senhaCompativelComBcrypt("á".repeat(37)));
        }
}

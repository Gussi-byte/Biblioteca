package com.library.demo.smoke;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Confere autorização e atualização da foto global pelos endpoints do portal. */
@AutoConfigureMockMvc
@SpringBootTest(properties = {
                "spring.datasource.url=jdbc:h2:mem:foto_portal;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
                "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=validate",
                "debug=false", "logging.level.root=WARN", "spring.main.banner-mode=off",
                "spring.security.oauth2.client.registration.google.client-id=test-client-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
class FotoContaPortalHttpTest {
        @TempDir
        static Path uploads;

        @DynamicPropertySource
        static void configurarUploads(DynamicPropertyRegistry propriedades) {
                propriedades.add("biblioteca.upload.diretorio", () -> uploads.toString());
        }

        @Autowired
        MockMvc mvc;
        @Autowired
        UsuarioRepository usuarios;
        @Autowired
        JdbcTemplate jdbc;

        @Test
        @Transactional
        void contaSemVinculoDeveEditarFotoGlobalComCsrfSemAlterarOutraConta() throws Exception {
                Usuario titular = conta("foto-portal@teste.local");
                titular.setGoogleSubject("google-foto-portal");
                titular.setFotoGoogleUrl("https://lh3.googleusercontent.com/foto-teste");
                usuarios.saveAndFlush(titular);
                Usuario outra = conta("outra-foto@teste.local");
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                titular.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_PORTAL"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexto);
                var pagina = mvc.perform(get("/portal").session(sessao)).andExpect(status().isOk()).andReturn();
                var csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);
                mvc.perform(get("/api/usuarios/me/foto").session(sessao))
                                .andExpect(status().isOk()).andExpect(jsonPath("$.fotoPersonalizada").value(false))
                                .andExpect(jsonPath("$.perfil").doesNotExist())
                                .andExpect(jsonPath("$.senha").doesNotExist());
                var bytes = new ByteArrayOutputStream();
                ImageIO.write(new BufferedImage(640, 320, BufferedImage.TYPE_INT_RGB), "png", bytes);
                var arquivo = new MockMultipartFile("arquivo", "imagem.png", "image/png", bytes.toByteArray());
                mvc.perform(multipart("/api/usuarios/me/foto").file(arquivo).session(sessao)
                                .with(request -> {
                                        request.setMethod("PUT");
                                        return request;
                                }))
                                .andExpect(status().isForbidden());
                mvc.perform(multipart("/api/usuarios/me/foto").file(arquivo).session(sessao)
                                .param("usuarioId", outra.getId().toString())
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .with(request -> {
                                        request.setMethod("PUT");
                                        return request;
                                }))
                                .andExpect(status().isOk()).andExpect(jsonPath("$.fotoPersonalizada").value(true));
                String url = usuarios.findById(titular.getId()).orElseThrow().getFotoPerfilUrl();
                assertTrue(url.startsWith("/uploads/perfis/" + titular.getId() + "/"));
                Path foto = uploads.resolve(url.substring("/uploads/".length()));
                assertTrue(Files.exists(foto));
                assertEquals(512, ImageIO.read(foto.toFile()).getWidth());
                assertNull(usuarios.findById(outra.getId()).orElseThrow().getFotoPerfilUrl());
                mvc.perform(delete("/api/usuarios/me/foto").session(sessao))
                                .andExpect(status().isForbidden());
                mvc.perform(delete("/api/usuarios/me/foto").session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken()))
                                .andExpect(status().isOk()).andExpect(jsonPath("$.fotoPersonalizada").value(false))
                                .andExpect(jsonPath("$.fotoPerfilUrl").value(titular.getFotoGoogleUrl()));
                assertEquals(0, jdbc.queryForObject("select count(*) from usuario_biblioteca where usuario_id = ?",
                                Integer.class, titular.getId()));
                mvc.perform(get("/api/usuarios/me/foto")).andExpect(status().is3xxRedirection());
        }

        private Usuario conta(String email) {
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario(email.startsWith("outra") ? "Outra conta" : "Titular do portal");
                usuario.setEmail(email);
                usuario.setSenha("senha-codificada-para-teste");
                usuario.setPerfil(PerfilUsuario.LEITOR);
                usuario.setAtivo(true);
                return usuarios.saveAndFlush(usuario);
        }
}

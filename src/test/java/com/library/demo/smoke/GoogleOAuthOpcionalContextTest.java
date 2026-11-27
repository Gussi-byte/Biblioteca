package com.library.demo.smoke;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** Garante que o login local funcione mesmo sem credenciais OAuth reais. */
@AutoConfigureMockMvc
@SpringBootTest(properties = {
                "spring.config.import=",
                "spring.datasource.url=jdbc:h2:mem:oauth_opcional;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.task.scheduling.enabled=false",
                "debug=false",
                "logging.level.root=WARN",
                "spring.main.banner-mode=off",
                "spring.security.oauth2.client.registration.google.client-id=google-cliente-desativado",
                "spring.security.oauth2.client.registration.google.client-secret=google-segredo-desativado"
})
class GoogleOAuthOpcionalContextTest {

        @Autowired
        private MockMvc mvc;

        @Test
        void deveManterLoginLocalSemOferecerGoogleQuandoDesativado() throws Exception {
                mvc.perform(get("/login"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(Matchers.not(
                                                Matchers.containsString("/conta/google/entrar"))));

                mvc.perform(get("/cadastro"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(Matchers.not(
                                                Matchers.containsString("/conta/google/cadastrar"))));
        }
}

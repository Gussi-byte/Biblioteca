package com.library.demo.configuracao;

import java.time.Duration;

import javax.sql.DataSource;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.SecurityFilterChain;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.web.authentication.rememberme.JdbcTokenRepositoryImpl;
import org.springframework.security.web.authentication.rememberme.PersistentTokenBasedRememberMeServices;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;
import org.springframework.security.web.authentication.RememberMeServices;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.library.demo.usuario.seguranca.FiltroLimiteTentativasLogin;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;
import org.springframework.security.authorization.AuthorizationDecision;
import com.library.demo.usuario.seguranca.ManipuladorFalhaLoginLocal;
import com.library.demo.usuario.seguranca.ManipuladorFalhaOAuthGoogle;
import com.library.demo.usuario.seguranca.ManipuladorSucessoLoginLocal;
import com.library.demo.usuario.seguranca.ManipuladorSucessoOAuthGoogle;
import com.library.demo.usuario.seguranca.ProtecaoTentativasLogin;
import com.library.demo.usuario.seguranca.ServicoDetalhesUsuario;
import com.library.demo.usuario.seguranca.ServicoUsuarioOidcGoogle;

/**
 * Define autenticação local e Google, autorização por perfil, login/logout e
 * os endpoints públicos. Esta é a política de segurança HTTP da aplicação.
 */
@Configuration
public class ConfiguracaoSeguranca {

    // Diretivas sem alterar scripts, estilos, fontes ou os formularios existentes.
    private static final String POLITICA_CSP_BASICA = String.join("; ",
            "base-uri 'self'",
            "object-src 'none'",
            "frame-ancestors 'none'");

    private static final String POLITICA_CSP_RELATORIO = String.join("; ",
            "default-src 'self'",
            "base-uri 'self'",
            "object-src 'none'",
            "frame-ancestors 'none'",
            "form-action 'self'",
            "script-src 'self'",
            "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com "
                    + "https://cdnjs.cloudflare.com",
            "font-src 'self' data: https://fonts.gstatic.com "
                    + "https://cdnjs.cloudflare.com",
            "img-src 'self' data: https://covers.openlibrary.org "
                    + "https://www.google.com",
            "frame-src https://www.google.com",
            "connect-src 'self'");

    private static final String POLITICA_PERMISSOES = String.join(", ",
            "camera=()",
            "microphone=()",
            "geolocation=()",
            "payment=()",
            "usb=()");

    private final ServicoUsuarioOidcGoogle servicoUsuarioOidcGoogle;
    private final ManipuladorFalhaOAuthGoogle manipuladorFalhaOAuthGoogle;
    private final ManipuladorSucessoOAuthGoogle manipuladorSucessoOAuthGoogle;

    public ConfiguracaoSeguranca(
            ServicoUsuarioOidcGoogle servicoUsuarioOidcGoogle,
            ManipuladorFalhaOAuthGoogle manipuladorFalhaOAuthGoogle,
            ManipuladorSucessoOAuthGoogle manipuladorSucessoOAuthGoogle) {
        this.servicoUsuarioOidcGoogle = servicoUsuarioOidcGoogle;
        this.manipuladorFalhaOAuthGoogle = manipuladorFalhaOAuthGoogle;
        this.manipuladorSucessoOAuthGoogle = manipuladorSucessoOAuthGoogle;
    }

    /**
     * Registra o cliente OAuth2 do Google com suporte tolerante a credenciais não informadas.
     * Caso o GOOGLE_CLIENT_ID não tenha sido configurado, utiliza credencial dummy
     * permitindo que a aplicação inicialize perfeitamente com login local e sem quebrar o contexto.
     */
    @Bean
    public ClientRegistrationRepository repositorioRegistroClientes(
            @Value("${spring.security.oauth2.client.registration.google.client-id:}") String clientId,
            @Value("${spring.security.oauth2.client.registration.google.client-secret:}") String clientSecret) {
        String idFinal = (clientId != null && !clientId.isBlank()) ? clientId.trim() : "google-cliente-desativado";
        String secretFinal = (clientSecret != null && !clientSecret.isBlank()) ? clientSecret.trim() : "google-segredo-desativado";

        ClientRegistration registroGoogle = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(idFinal)
                .clientSecret(secretFinal)
                .scope("openid", "profile", "email")
                .build();

        return new InMemoryClientRegistrationRepository(registroGoogle);
    }

    /** Monta a cadeia de filtros e conecta os handlers do fluxo OAuth2. */
    @Bean
    public SecurityFilterChain cadeiaFiltrosSeguranca(
            HttpSecurity segurancaHttp,
            RememberMeServices servicoRememberMe,
            ProtecaoTentativasLogin protecaoTentativasLogin,
            ManipuladorFalhaLoginLocal manipuladorFalhaLoginLocal,
            ManipuladorSucessoLoginLocal manipuladorSucessoLoginLocal,
            AcessoAdministrativoPortal acessoPortal)
            throws Exception {
        segurancaHttp
                .headers(cabecalhos -> cabecalhos
                        .addHeaderWriter(new StaticHeadersWriter(
                                "Content-Security-Policy", POLITICA_CSP_BASICA))
                        .contentTypeOptions(opcoes -> { })
                        .frameOptions(frame -> frame.deny())
                        .referrerPolicy(referencia -> referencia.policy(
                                ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .permissionsPolicyHeader(permissoes -> permissoes.policy(
                                POLITICA_PERMISSOES))
                        .httpStrictTransportSecurity(hsts -> hsts
                                .maxAgeInSeconds(31_536_000)
                                .includeSubDomains(false)
                                .preload(false))
                        .contentSecurityPolicy(csp -> csp
                                .policyDirectives(POLITICA_CSP_RELATORIO)
                                .reportOnly()))
                .sessionManagement(sessao -> sessao
                        .sessionFixation(fixacao -> fixacao.changeSessionId())
                        .enableSessionUrlRewriting(false))
                .authorizeHttpRequests(autorizacao -> autorizacao
                        .requestMatchers("/portal/administracao", "/portal/administracao/**")
                        .access((autenticacao, contexto) -> new AuthorizationDecision(
                                acessoPortal.permitido(autenticacao.get(), contexto.getRequest())))
                        .requestMatchers(
                                "/",
                                "/portal",
                                "/portal/bibliotecas",
                                "/bibliotecas/*/login",
                                "/bibliotecas/*/cadastro",
                                "/inicio",
                                "/login",
                                "/login/",
                                "/oauth2/**",
                                "/login/oauth2/**",
                                "/conta/google/entrar",
                                "/conta/google/cadastrar",
                                "/acervo",
                                "/estante/**",
                                "/cadastro",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/img/**",
                                "/assets/**",
                                "/uploads/**")
                        .permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/bibliotecas/*/acessar")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/acervo/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/preferencias/tema")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/usuarios")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/usuarios/me",
                                "/api/emprestimos/me")
                        .authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/usuarios/me")
                        .authenticated()
                        .requestMatchers("/api/usuarios/me/**")
                        .authenticated()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/renovacoes/**")
                        .authenticated()
                        .requestMatchers("/api/renovacoes/**")
                        .hasAnyRole("LEITOR", "BIBLIOTECARIO", "ADMINISTRADOR")
                        .requestMatchers("/actuator/**")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers("/api/preferencias/**")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers("/usuarios")
                        .hasAnyRole("BIBLIOTECARIO", "ADMINISTRADOR")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/gestao/usuarios/*/exclusao")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/gestao/usuarios/**")
                        .hasAnyRole("BIBLIOTECARIO", "ADMINISTRADOR")
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/gestao/usuarios/*/perfil")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/gestao/usuarios/*")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/gestao/usuarios/*/notificacoes")
                        .hasAnyRole("BIBLIOTECARIO", "ADMINISTRADOR")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/gestao/usuarios/*/historico/*/reverter")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/gestao/usuarios/*/status")
                        .hasAnyRole("BIBLIOTECARIO", "ADMINISTRADOR")
                        .requestMatchers(
                                "/repositorio",
                                "/repositorio/**",
                                "/emprestimos",
                                "/emprestimos/**",
                                "/api/obras/**",
                                "/api/emprestimos/**",
                                "/api/usuarios",
                                "/api/usuarios/**",
                                "/api/admin/acervo/**",
                                "/api/admin/reservas/**",
                                "/api/admin/renovacoes/**")
                        .hasAnyRole("BIBLIOTECARIO", "ADMINISTRADOR")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reservas/**")
                        .authenticated()
                        .requestMatchers("/api/reservas/**")
                        .hasAnyRole("LEITOR", "BIBLIOTECARIO", "ADMINISTRADOR")
                        .anyRequest()
                        .authenticated())
                .formLogin(formulario -> formulario
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .successHandler(manipuladorSucessoLoginLocal)
                        .failureHandler(manipuladorFalhaLoginLocal)
                        .permitAll())
                .oauth2Login(oauth -> oauth
                        .loginPage("/login")
                        .userInfoEndpoint(informacoesUsuario -> informacoesUsuario
                                .oidcUserService(servicoUsuarioOidcGoogle::loadUser))
                        .successHandler(manipuladorSucessoOAuthGoogle)
                        .failureHandler(manipuladorFalhaOAuthGoogle))
                .rememberMe(lembrar -> lembrar
                        .rememberMeServices(servicoRememberMe))
                .logout(saida -> saida
                        .logoutSuccessUrl("/portal")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll());

        segurancaHttp.addFilterBefore(
                new FiltroLimiteTentativasLogin(protecaoTentativasLogin),
                UsernamePasswordAuthenticationFilter.class);

        return segurancaHttp.build();
    }

    /** Usa a tabela criada pelo Flyway; nunca deixa o Spring alterar o schema. */
    @Bean
    public PersistentTokenRepository repositorioTokensPersistentes(
            DataSource fonteDados) {
        JdbcTokenRepositoryImpl repositorio = new JdbcTokenRepositoryImpl();
        repositorio.setDataSource(fonteDados);
        return repositorio;
    }

    /**
     * Explicita os atributos do cookie persistente que o DSL nao expoe.
     * SameSite=Lax preserva os retornos OAuth por navegacao de topo e reduz o
     * envio do cookie em requisicoes cross-site iniciadas em segundo plano.
     */
    @Bean
    public RememberMeServices servicoRememberMe(
            PersistentTokenRepository repositorioTokensPersistentes,
            ServicoDetalhesUsuario servicoDetalhesUsuario,
            PropriedadesRememberMe propriedadesRememberMe) {
        int validadeSegundos = Math.toIntExact(Duration
                .ofDays(propriedadesRememberMe.getValidadeDias())
                .toSeconds());
        var servico = new PersistentTokenBasedRememberMeServices(
                propriedadesRememberMe.getChave(),
                servicoDetalhesUsuario,
                repositorioTokensPersistentes);

        servico.setParameter("remember-me");
        servico.setCookieName("BIBLIOTECA_LEMBRAR");
        servico.setTokenValiditySeconds(validadeSegundos);
        servico.setUseSecureCookie(propriedadesRememberMe.isCookieSeguro());
        servico.setCookieCustomizer(cookie -> {
            cookie.setHttpOnly(true);
            cookie.setPath("/");
            cookie.setAttribute("SameSite", "Lax");
        });
        return servico;
    }
}

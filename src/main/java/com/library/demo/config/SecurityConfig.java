package com.library.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import com.library.demo.usuario.security.CustomUserDetailsService;
import com.library.demo.usuario.security.GoogleOAuthFailureHandler;
import com.library.demo.usuario.security.GoogleOAuthSuccessHandler;
import com.library.demo.usuario.security.GoogleOidcUserService;

/**
 * Define autenticação local e Google, autorização por perfil, login/logout e
 * os endpoints públicos. Esta é a política de segurança HTTP da aplicação.
 */
@Configuration
public class SecurityConfig {

    private final CustomUserDetailsService customUserDetailsService;
    private final GoogleOidcUserService googleOidcUserService;
    private final GoogleOAuthFailureHandler googleOAuthFailureHandler;
    private final GoogleOAuthSuccessHandler googleOAuthSuccessHandler;
    private final PasswordEncoder passwordEncoder;

    public SecurityConfig(
            CustomUserDetailsService customUserDetailsService,
            GoogleOidcUserService googleOidcUserService,
            GoogleOAuthFailureHandler googleOAuthFailureHandler,
            GoogleOAuthSuccessHandler googleOAuthSuccessHandler,
            PasswordEncoder passwordEncoder) {
        this.customUserDetailsService = customUserDetailsService;
        this.googleOidcUserService = googleOidcUserService;
        this.googleOAuthFailureHandler = googleOAuthFailureHandler;
        this.googleOAuthSuccessHandler = googleOAuthSuccessHandler;
        this.passwordEncoder = passwordEncoder;
    }

    /** Adapta o serviço de usuários e o BCrypt ao provedor de login local. */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(customUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    /** Monta a cadeia de filtros e conecta os handlers do fluxo OAuth2. */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {
        http
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/",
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
                        .requestMatchers("/api/renovacoes/**")
                        .authenticated()
                        .requestMatchers("/actuator/**")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers("/api/preferencias/**")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers(
                                "/repositorio",
                                "/repositorio/**",
                                "/emprestimos",
                                "/emprestimos/**",
                                "/api/obras/**",
                                "/api/emprestimos/**",
                                "/api/usuarios",
                                "/api/usuarios/**",
                                "/api/admin/reservas/**",
                                "/api/admin/renovacoes/**")
                        .hasAnyRole("BIBLIOTECARIO", "ADMINISTRADOR")
                        .requestMatchers("/api/reservas/**")
                        .authenticated()
                        .anyRequest()
                        .authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/login?erro=true")
                        .permitAll())
                .oauth2Login(oauth -> oauth
                        .loginPage("/login")
                        .userInfoEndpoint(userInfo -> userInfo
                                .oidcUserService(googleOidcUserService::loadUser))
                        .successHandler(googleOAuthSuccessHandler)
                        .failureHandler(googleOAuthFailureHandler))
                .logout(logout -> logout.logoutSuccessUrl("/"));

        return http.build();
    }
}

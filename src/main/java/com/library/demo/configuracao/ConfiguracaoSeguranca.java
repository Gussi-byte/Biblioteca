package com.library.demo.configuracao;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import com.library.demo.usuario.seguranca.ManipuladorFalhaOAuthGoogle;
import com.library.demo.usuario.seguranca.ManipuladorSucessoOAuthGoogle;
import com.library.demo.usuario.seguranca.ServicoDetalhesUsuario;
import com.library.demo.usuario.seguranca.ServicoUsuarioOidcGoogle;

/**
 * Define autenticação local e Google, autorização por perfil, login/logout e
 * os endpoints públicos. Esta é a política de segurança HTTP da aplicação.
 */
@Configuration
public class ConfiguracaoSeguranca {

    private final ServicoDetalhesUsuario servicoDetalhesUsuario;
    private final ServicoUsuarioOidcGoogle servicoUsuarioOidcGoogle;
    private final ManipuladorFalhaOAuthGoogle manipuladorFalhaOAuthGoogle;
    private final ManipuladorSucessoOAuthGoogle manipuladorSucessoOAuthGoogle;
    private final PasswordEncoder codificadorSenha;

    public ConfiguracaoSeguranca(
            ServicoDetalhesUsuario servicoDetalhesUsuario,
            ServicoUsuarioOidcGoogle servicoUsuarioOidcGoogle,
            ManipuladorFalhaOAuthGoogle manipuladorFalhaOAuthGoogle,
            ManipuladorSucessoOAuthGoogle manipuladorSucessoOAuthGoogle,
            PasswordEncoder codificadorSenha) {
        this.servicoDetalhesUsuario = servicoDetalhesUsuario;
        this.servicoUsuarioOidcGoogle = servicoUsuarioOidcGoogle;
        this.manipuladorFalhaOAuthGoogle = manipuladorFalhaOAuthGoogle;
        this.manipuladorSucessoOAuthGoogle = manipuladorSucessoOAuthGoogle;
        this.codificadorSenha = codificadorSenha;
    }

    /** Adapta o serviço de usuários e o BCrypt ao provedor de login local. */
    @Bean
    public DaoAuthenticationProvider provedorAutenticacao() {
        DaoAuthenticationProvider provedor =
                new DaoAuthenticationProvider(servicoDetalhesUsuario);
        provedor.setPasswordEncoder(codificadorSenha);
        return provedor;
    }

    /** Monta a cadeia de filtros e conecta os handlers do fluxo OAuth2. */
    @Bean
    public SecurityFilterChain cadeiaFiltrosSeguranca(HttpSecurity segurancaHttp)
            throws Exception {
        segurancaHttp
                .authenticationProvider(provedorAutenticacao())
                .authorizeHttpRequests(autorizacao -> autorizacao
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
                .formLogin(formulario -> formulario
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/login?erro=true")
                        .permitAll())
                .oauth2Login(oauth -> oauth
                        .loginPage("/login")
                        .userInfoEndpoint(informacoesUsuario -> informacoesUsuario
                                .oidcUserService(servicoUsuarioOidcGoogle::loadUser))
                        .successHandler(manipuladorSucessoOAuthGoogle)
                        .failureHandler(manipuladorFalhaOAuthGoogle))
                .logout(saida -> saida.logoutSuccessUrl("/"));

        return segurancaHttp.build();
    }
}

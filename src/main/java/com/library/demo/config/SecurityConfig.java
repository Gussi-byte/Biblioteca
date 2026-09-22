package com.library.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import com.library.demo.usuario.security.CustomUserDetailsService;

@Configuration
public class SecurityConfig {

        private final CustomUserDetailsService customUserDetailsService;
        private final PasswordEncoder passwordEncoder;

        public SecurityConfig(
                        CustomUserDetailsService customUserDetailsService,
                        PasswordEncoder passwordEncoder) {

                this.customUserDetailsService = customUserDetailsService;
                this.passwordEncoder = passwordEncoder;
        }

        @Bean
        public DaoAuthenticationProvider authenticationProvider() {

                DaoAuthenticationProvider provider = new DaoAuthenticationProvider(customUserDetailsService);

                provider.setPasswordEncoder(passwordEncoder);

                return provider;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http)
                        throws Exception {

                http

                                /*
                                 * =====================================================
                                 * AUTENTICAÇÃO
                                 * =====================================================
                                 */
                                .authenticationProvider(authenticationProvider())

                                /*
                                 * =====================================================
                                 * AUTORIZAÇÃO DAS ROTAS
                                 * =====================================================
                                 */
                                .authorizeHttpRequests(auth -> auth

                                                /*
                                                 * -------------------------------------------------
                                                 * ROTAS E RECURSOS PÚBLICOS
                                                 * -------------------------------------------------
                                                 */
                                                .requestMatchers(
                                                                "/",
                                                                "/login",
                                                                "/login/",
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
                                                                HttpMethod.GET,
                                                                "/api/acervo/**")
                                                .permitAll()

                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/usuarios")
                                                .permitAll()

                                                .requestMatchers(HttpMethod.GET,
                                                                "/api/usuarios/me",
                                                                "/api/emprestimos/me")
                                                .authenticated()

                                                .requestMatchers("/api/renovacoes/**").authenticated()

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

                                                .hasAnyRole(
                                                                "BIBLIOTECARIO",
                                                                "ADMINISTRADOR")

                                                .requestMatchers(
                                                                "/api/reservas/**")
                                                .authenticated()

                                                .anyRequest()
                                                .authenticated())

                                /*
                                 * =====================================================
                                 * LOGIN
                                 * =====================================================
                                 */
                                .formLogin(form -> form

                                                .loginPage("/login")

                                                .loginProcessingUrl("/login")

                                                .usernameParameter("username")

                                                .passwordParameter("password")

                                                .defaultSuccessUrl("/", true)

                                                .failureUrl("/login?erro=true")

                                                .permitAll())

                                /*
                                 * =====================================================
                                 * LOGOUT
                                 * =====================================================
                                 */
                                .logout(logout -> logout

                                                .logoutSuccessUrl("/"));

                return http.build();
        }
}

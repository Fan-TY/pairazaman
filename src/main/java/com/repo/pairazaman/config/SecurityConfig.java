package com.repo.pairazaman.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    static RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.fromHierarchy("""
                ROLE_GERENTE > ROLE_SECRETARIA
                ROLE_GERENTE > ROLE_COBRANZA
                ROLE_GERENTE > ROLE_TECNICO
                """);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/webjars/**", "/error").permitAll()
                        .requestMatchers("/login").permitAll()
                        .requestMatchers("/api/clientes/**").hasAnyRole("GERENTE", "SECRETARIA", "COBRANZA")
                        .requestMatchers("/api/reclamos/**").hasAnyRole("GERENTE", "SECRETARIA", "TECNICO")
                        .requestMatchers("/api/incidencias/**").hasAnyRole("GERENTE", "TECNICO")
                        .requestMatchers("/api/**").hasRole("GERENTE")
                        .requestMatchers("/reportes/**").hasRole("GERENTE")
                        .requestMatchers("/alertas/**").hasAnyRole("GERENTE", "SECRETARIA", "COBRANZA")
                        .requestMatchers("/usuarios/**", "/planes/**").hasRole("GERENTE")
                        .requestMatchers("/camaras/**").hasRole("GERENTE")
                        .requestMatchers("/contratos/**").hasAnyRole("GERENTE", "SECRETARIA")
                        .requestMatchers("/clientes/nuevo", "/clientes/editar/**").hasAnyRole("GERENTE", "SECRETARIA")
                        .requestMatchers(HttpMethod.GET, "/clientes", "/clientes/*").hasAnyRole("GERENTE", "SECRETARIA", "COBRANZA")
                        .requestMatchers("/clientes/**").hasAnyRole("GERENTE", "SECRETARIA")
                        .requestMatchers(HttpMethod.GET, "/instalaciones").hasAnyRole("GERENTE", "SECRETARIA", "TECNICO")
                        .requestMatchers("/instalaciones/mis-ordenes/**").hasAnyRole("GERENTE", "TECNICO")
                        .requestMatchers(HttpMethod.POST, "/instalaciones/*/estado").hasAnyRole("GERENTE", "SECRETARIA", "TECNICO")
                        .requestMatchers("/instalaciones/**", "/tecnicos/**").hasAnyRole("GERENTE", "SECRETARIA")
                        .requestMatchers("/reclamos/**").hasAnyRole("GERENTE", "SECRETARIA", "TECNICO")
                        .requestMatchers("/incidencias/eliminar/**").hasRole("GERENTE")
                        .requestMatchers("/incidencias/**").hasAnyRole("GERENTE", "TECNICO")
                        .requestMatchers("/pagos/**").hasAnyRole("GERENTE", "COBRANZA")
                        .anyRequest().authenticated()
                )
                .formLogin(login -> login
                        .loginPage("/login")
                        .usernameParameter("email")
                        .defaultSuccessUrl("/dashboard", true)
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout=true")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                                request -> request.getRequestURI().startsWith("/api/"))
                        .accessDeniedPage("/acceso-denegado")
                );

        return http.build();
    }
}
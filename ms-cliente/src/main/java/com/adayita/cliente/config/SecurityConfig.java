package com.adayita.cliente.config;

import jakarta.servlet.DispatcherType;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final AccessFilter accessFilter;

    public SecurityConfig(AccessFilter accessFilter) {
        this.accessFilter = accessFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                .httpBasic(AbstractHttpConfigurer::disable)

                .formLogin(AbstractHttpConfigurer::disable)

                .logout(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                (request, response, ex) -> {

                                    response.setStatus(401);

                                    response.setContentType(
                                            "application/json;charset=UTF-8"
                                    );

                                    response.getWriter().write(
                                            """
                                            {
                                                "status": 401,
                                                "message": "Token requerido o inválido"
                                            }
                                            """
                                    );
                                }
                        )

                        .accessDeniedHandler(
                                (request, response, ex) -> {

                                    response.setStatus(403);

                                    response.setContentType(
                                            "application/json;charset=UTF-8"
                                    );

                                    response.getWriter().write(
                                            """
                                            {
                                                "status": 403,
                                                "message": "No tienes permisos para realizar esta operación"
                                            }
                                            """
                                    );
                                }
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/**"
                        ).permitAll()

                        // Actuator y documentación
                        .requestMatchers(
                                HttpMethod.GET,
                                "/actuator/health",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/api-docs",
                                "/api-docs/**"
                        ).permitAll()

                        // Clientes inactivos: solo ADMIN
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/clientes/inactivos"
                        ).hasRole("ADMIN")

                        // Consultar y buscar clientes
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/clientes",
                                "/api/clientes/{id:[0-9]+}",
                                "/api/clientes/coincidencias"
                        ).hasAnyRole("ADMIN", "CAJERO")

                        // Registrar clientes
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/clientes"
                        ).hasAnyRole("ADMIN", "CAJERO")

                        // Actualizar clientes
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/clientes/{id:[0-9]+}"
                        ).hasAnyRole("ADMIN", "CAJERO")

                        // Desactivar clientes
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/clientes/{id:[0-9]+}"
                        ).hasRole("ADMIN")

                        // Reactivar clientes
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/clientes/{id:[0-9]+}/reactivar"
                        ).hasRole("ADMIN")

                        .anyRequest().denyAll()
                )

                .addFilterBefore(
                        accessFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public FilterRegistrationBean<AccessFilter>
    accessFilterRegistration(AccessFilter filter) {

        FilterRegistrationBean<AccessFilter> registration =
                new FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }
}
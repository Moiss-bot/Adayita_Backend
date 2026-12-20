package com.adayita.inventario.security;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtFilter,
            InternalTokenService internalTokenService
    ) throws Exception {

        InternalAuthenticationFilter internalFilter =
                new InternalAuthenticationFilter(
                        internalTokenService
                );

        return http

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .httpBasic(basic -> basic.disable())

                .formLogin(form -> form.disable())

                .logout(logout -> logout.disable())

                .exceptionHandling(ex -> ex

                        .authenticationEntryPoint(
                                (request, response, exception) ->
                                        responderError(
                                                response,
                                                HttpServletResponse.SC_UNAUTHORIZED,
                                                "Autenticación requerida"
                                        )
                        )

                        .accessDeniedHandler(
                                (request, response, exception) ->
                                        responderError(
                                                response,
                                                HttpServletResponse.SC_FORBIDDEN,
                                                "No tienes permisos para realizar esta operación"
                                        )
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

                        // Comunicación interna con ms-ventas

                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/inventario/{id}/descontar",
                                "/internal/inventario/{id}/reponer"
                        ).hasRole("SERVICE_VENTAS")

                        // Comunicación interna con ms-caja.
                        // El controlador verifica también
                        // X-Caja-Internal-Token.

                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/inventario/inicial",
                                "/internal/inventario/{id}/cierre"
                        ).hasAnyRole("ADMIN", "CAJERO")

                        .requestMatchers(HttpMethod.POST, "/internal/inventario/{id}/reabrir")
                        .hasRole("ADMIN")

                        // Bloquear las demás rutas internas

                        .requestMatchers(
                                "/internal/**"
                        ).denyAll()

                        // Monitoreo y documentación

                        .requestMatchers(
                                HttpMethod.GET,
                                "/actuator/health",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/api-docs",
                                "/api-docs/**",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // Historial de inventario: ADMIN

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/inventario",
                                "/api/inventario/fecha/{fecha}",
                                "/api/inventario/{id}/movimientos",
                                "/api/inventario/movimientos/usuario/{usuarioId}",
                                "/api/inventario/movimientos/venta/{ventaId}"
                        ).hasRole("ADMIN")

                        // Ajustes manuales: ADMIN

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/inventario/{id}/ajustes"
                        ).hasRole("ADMIN")

                        // Consulta de inventario

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/inventario/actual",
                                "/api/inventario/{id:[0-9]+}"
                        ).hasAnyRole("ADMIN", "CAJERO")

                        // Producción adicional

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/inventario/{id}/produccion"
                        ).hasAnyRole("ADMIN", "CAJERO")

                        // Impedir apertura y cierre directos

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/inventario/inicial",
                                "/api/inventario/{id}/cierre"
                        ).denyAll()

                        // Denegar cualquier otra solicitud

                        .anyRequest().denyAll()
                )

                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                .addFilterAfter(
                        internalFilter,
                        JwtAuthenticationFilter.class
                )

                .build();
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter>
    jwtFilterRegistration(
            JwtAuthenticationFilter jwtFilter
    ) {

        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(jwtFilter);

        registration.setEnabled(false);

        return registration;
    }

    private void responderError(
            HttpServletResponse response,
            int status,
            String mensaje
    ) throws IOException {

        response.setStatus(status);

        response.setContentType("application/json");

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        response.getWriter().write(
                "{\"status\":" + status
                        + ",\"message\":\""
                        + mensaje + "\"}"
        );
    }
}
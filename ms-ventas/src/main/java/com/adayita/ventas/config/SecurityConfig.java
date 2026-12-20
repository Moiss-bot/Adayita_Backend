package com.adayita.ventas.config;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.NullSecurityContextRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final ZoneId ZONA_PERU =
            ZoneId.of("America/Lima");

    private final AccessFilter accessFilter;
    private final ObjectMapper objectMapper;
    private final boolean swaggerEnabled;

    public SecurityConfig(
            AccessFilter accessFilter,
            ObjectMapper objectMapper,

            @Value("${springdoc.swagger-ui.enabled:true}")
            boolean swaggerEnabled
    ) {

        this.accessFilter = accessFilter;
        this.objectMapper = objectMapper;
        this.swaggerEnabled = swaggerEnabled;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http

                // DESHABILITAR MECANISMOS NO UTILIZADOS

                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)

                // SEGURIDAD SIN SESIONES

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .securityContext(context ->
                        context.securityContextRepository(
                                new NullSecurityContextRepository()
                        )
                )

                // MANEJO DE ERRORES DE SEGURIDAD

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                (request, response, ex) -> {

                                    response.setHeader(
                                            HttpHeaders.WWW_AUTHENTICATE,
                                            "Bearer"
                                    );

                                    escribirError(
                                            response,
                                            HttpServletResponse.SC_UNAUTHORIZED,
                                            "Unauthorized",
                                            "Token requerido o inválido"
                                    );
                                }
                        )

                        .accessDeniedHandler(
                                (request, response, ex) ->
                                        escribirError(
                                                response,
                                                HttpServletResponse.SC_FORBIDDEN,
                                                "Forbidden",
                                                "No tienes permisos para realizar esta operación"
                                        )
                        )
                )

                // AUTORIZACION DE RUTAS

                .authorizeHttpRequests(auth -> {

                    // SOLICITUDES OPTIONS

                    auth.requestMatchers(
                            HttpMethod.OPTIONS,
                            "/**"
                    ).permitAll();

                    // ESTADO DEL MICROSERVICIO

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/actuator/health"
                    ).permitAll();

                    // SWAGGER SEGUN EL ENTORNO

                    if (swaggerEnabled) {

                        auth.requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/api-docs",
                                "/api-docs/**"
                        ).permitAll();

                    } else {

                        auth.requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/api-docs",
                                "/api-docs/**"
                        ).denyAll();
                    }

                    auth.requestMatchers(HttpMethod.POST, "/internal/ventas/jornadas/*/reabrir").hasRole("ADMIN");

                    // COMUNICACION INTERNA CON MS-CAJA

                    auth.requestMatchers(
                            HttpMethod.POST,
                            "/internal/ventas/jornadas/abrir",
                            "/internal/ventas/jornadas/*/cerrar"
                    ).hasAnyRole(
                            "ADMIN",
                            "CAJERO"
                    );

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/internal/ventas/jornadas/*"
                    ).hasAnyRole(
                            "ADMIN",
                            "CAJERO"
                    );

                    // DENEGAR OTRAS RUTAS INTERNAS

                    auth.requestMatchers(
                            "/internal/**"
                    ).denyAll();

                    // HISTORIAL GENERAL

                    auth.requestMatchers(
                            "/api/ventas/historial",
                            "/api/ventas/historial/**"
                    ).hasRole("ADMIN");

                    // EXPORTACION EXCEL

                    auth.requestMatchers(
                            "/api/ventas/exportar/**"
                    ).hasRole("ADMIN");

                    // CONSULTAR VENTAS POR TRABAJADOR

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/api/ventas/usuario/**"
                    ).hasRole("ADMIN");

                    // CONSULTAR PAGOS POR TRABAJADOR

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/api/ventas/pagos/usuario/**"
                    ).hasRole("ADMIN");

                    // CONSULTAR COBRANZAS GENERALES

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/api/ventas/pagos",
                            "/api/ventas/pagos/total"
                    ).hasRole("ADMIN");

                    // LISTAR TODAS LAS VENTAS

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/api/ventas"
                    ).hasRole("ADMIN");

                    // ANULAR VENTAS

                    auth.requestMatchers(
                            HttpMethod.PUT,
                            "/api/ventas/*/anular"
                    ).hasRole("ADMIN");

                    // PROHIBIR ELIMINACION DE VENTAS Y PAGOS

                    auth.requestMatchers(
                            HttpMethod.DELETE,
                            "/api/ventas",
                            "/api/ventas/**"
                    ).denyAll();

                    // OPERACIONES DE ADMIN Y CAJERO

                    auth.requestMatchers(
                            "/api/ventas",
                            "/api/ventas/**"
                    ).hasAnyRole(
                            "ADMIN",
                            "CAJERO"
                    );

                    // BLOQUEAR RUTAS NO AUTORIZADAS

                    auth.anyRequest().denyAll();
                })

                // INCORPORAR FILTRO JWT

                .addFilterBefore(
                        accessFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    // EVITAR EL REGISTRO DUPLICADO DEL FILTRO

    @Bean
    public FilterRegistrationBean<AccessFilter>
    accessFilterRegistration(
            AccessFilter filter
    ) {

        FilterRegistrationBean<AccessFilter> registration =
                new FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }

    // RESPUESTAS JSON DE SEGURIDAD

    private void escribirError(
            HttpServletResponse response,
            int status,
            String error,
            String mensaje
    ) throws IOException {

        response.setStatus(status);

        response.setContentType(
                MediaType.APPLICATION_JSON_VALUE
        );

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        response.setHeader(
                HttpHeaders.CACHE_CONTROL,
                "no-store"
        );

        Map<String, Object> body = Map.of(

                "timestamp",
                OffsetDateTime.now(ZONA_PERU).toString(),

                "status",
                status,

                "error",
                error,

                "message",
                mensaje
        );

        objectMapper.writeValue(
                response.getOutputStream(),
                body
        );
    }
}
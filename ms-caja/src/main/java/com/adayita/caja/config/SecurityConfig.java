package com.adayita.caja.config;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.DispatcherType;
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

                // MANEJO DE ERRORES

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

                    // DESPACHOS INTERNOS DE ERROR

                    auth.dispatcherTypeMatchers(
                            DispatcherType.ERROR
                    ).permitAll();

                    // SOLICITUDES OPTIONS

                    auth.requestMatchers(
                            HttpMethod.OPTIONS,
                            "/**"
                    ).permitAll();

                    // MONITOREO

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/actuator/health"
                    ).permitAll();

                    // SWAGGER SEGUN ENTORNO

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

                    // HISTORIAL GENERAL DE CAJAS

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/api/caja",
                            "/api/caja/fecha/**",
                            "/api/caja/{id:[0-9]+}"
                    ).hasRole("ADMIN");

                    // CONSULTAR CAJA ACTUAL

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/api/caja/actual"
                    ).hasAnyRole(
                            "ADMIN",
                            "CAJERO"
                    );

                    // CONSULTAR RESUMEN Y MOVIMIENTOS

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/api/caja/{id:[0-9]+}/resumen",
                            "/api/caja/{id:[0-9]+}/movimientos"
                    ).hasAnyRole(
                            "ADMIN",
                            "CAJERO"
                    );

                    // REAPERTURAS: exclusivamente ADMIN
                    auth.requestMatchers(HttpMethod.POST, "/api/caja/{id:[0-9]+}/reapertura").hasRole("ADMIN");
                    auth.requestMatchers(HttpMethod.GET, "/api/caja/{id:[0-9]+}/reaperturas").hasRole("ADMIN");

                    // APERTURA Y CIERRE DE CAJA

                    auth.requestMatchers(
                            HttpMethod.POST,
                            "/api/caja/apertura",
                            "/api/caja/{id:[0-9]+}/cierre"
                    ).hasAnyRole(
                            "ADMIN",
                            "CAJERO"
                    );

                    // REGISTRAR INGRESOS Y EGRESOS

                    auth.requestMatchers(
                            HttpMethod.POST,
                            "/api/caja/{id:[0-9]+}/movimientos"
                    ).hasAnyRole(
                            "ADMIN",
                            "CAJERO"
                    );

                    // PROHIBIR ELIMINACION

                    auth.requestMatchers(
                            HttpMethod.DELETE,
                            "/api/caja",
                            "/api/caja/**"
                    ).denyAll();

                    // DENEGAR OTRAS RUTAS

                    auth.anyRequest().denyAll();
                })

                // INCORPORAR FILTRO JWT

                .addFilterBefore(

                        accessFilter,

                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    // EVITAR REGISTRO DUPLICADO DEL FILTRO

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

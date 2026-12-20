package com.adayita.gateway.config;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;

import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(

            ServerHttpSecurity http,

            @Value("${springdoc.swagger-ui.enabled:false}")
            boolean swaggerEnabled

    ) {

        return http

                .csrf(ServerHttpSecurity.CsrfSpec::disable)

                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)

                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)

                .logout(ServerHttpSecurity.LogoutSpec::disable)

                .requestCache(
                        ServerHttpSecurity.RequestCacheSpec::disable
                )

                .securityContextRepository(
                        NoOpServerSecurityContextRepository
                                .getInstance()
                )

                .authorizeExchange(exchange -> {

                    // BLOQUEAR RUTAS INTERNAS

                    exchange.pathMatchers(
                            "/internal",
                            "/internal/**"
                    ).denyAll();

                    // SOLICITUDES OPTIONS

                    exchange.pathMatchers(
                            HttpMethod.OPTIONS,
                            "/api/**"
                    ).permitAll();

                    // BIENVENIDA Y MONITOREO

                    exchange.pathMatchers(
                            HttpMethod.GET,
                            "/",
                            "/actuator/health"
                    ).permitAll();

                    // DOCUMENTACION SWAGGER

                    if (swaggerEnabled) {

                        exchange.pathMatchers(
                                HttpMethod.GET,
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/webjars/swagger-ui/**",
                                "/api-docs",
                                "/api-docs/swagger-config",
                                "/docs/auth",
                                "/docs/productos",
                                "/docs/inventario",
                                "/docs/clientes",
                                "/docs/ventas",
                                "/docs/caja"
                        ).permitAll();
                    }

                    // RUTAS PROTEGIDAS POR JWT AUTH FILTER

                    exchange.pathMatchers(
                            "/api/auth/**",
                            "/api/productos/**",
                            "/api/inventario/**",
                            "/api/clientes/**",
                            "/api/ventas/**",
                            "/api/caja/**"
                    ).permitAll();

                    // DENEGAR CUALQUIER OTRA RUTA

                    exchange.anyExchange().denyAll();
                })

                .build();
    }
}
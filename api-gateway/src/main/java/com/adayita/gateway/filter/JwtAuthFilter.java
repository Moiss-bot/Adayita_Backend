package com.adayita.gateway.filter;

import com.adayita.gateway.service.JwtService;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;

import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private final JwtService jwtService;

    @Value("${springdoc.swagger-ui.enabled:false}")
    private boolean swaggerEnabled;

    private static final Set<String> DOCUMENTACION = Set.of(

            "/docs/auth",

            "/docs/productos",

            "/docs/inventario",

            "/docs/clientes",

            "/docs/ventas",

            "/docs/caja"
    );

    public JwtAuthFilter(JwtService jwtService) {

        this.jwtService = jwtService;
    }

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain
    ) {

        String path = exchange.getRequest()
                .getURI()
                .getPath();

        HttpMethod method =
                exchange.getRequest().getMethod();

        // PERMITIR PREFLIGHT Y RUTAS PUBLICAS

        if (HttpMethod.OPTIONS.equals(method)
                || isPublicPath(path, method)) {

            return chain.filter(exchange);
        }

        // OBTENER TOKEN JWT

        String authorization =
                exchange.getRequest()
                        .getHeaders()
                        .getFirst(HttpHeaders.AUTHORIZATION);

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {

            return unauthorized(
                    exchange,
                    "Token de acceso requerido"
            );
        }

        // EXTRAER TOKEN

        String token =
                authorization.substring(7).trim();

        // VALIDAR TOKEN

        if (token.isEmpty()
                || !jwtService.isValid(token)) {

            return unauthorized(
                    exchange,
                    "Token vencido o inválido"
            );
        }

        return chain.filter(exchange);
    }

    private boolean isPublicPath(
            String path,
            HttpMethod method
    ) {

        // LOGIN

        if (HttpMethod.POST.equals(method)
                && path.equals("/api/auth/login")) {

            return true;
        }

        // BIENVENIDA Y MONITOREO

        if (HttpMethod.GET.equals(method)
                && (
                path.equals("/")
                        || path.equals("/actuator/health")
        )) {

            return true;
        }

        // DOCUMENTACION SOLO SI ESTA HABILITADA

        return swaggerEnabled

                && HttpMethod.GET.equals(method)

                && DOCUMENTACION.contains(path);
    }

    // RESPUESTA NO AUTORIZADA

    private Mono<Void> unauthorized(
            ServerWebExchange exchange,
            String message
    ) {

        exchange.getResponse()
                .setStatusCode(HttpStatus.UNAUTHORIZED);

        exchange.getResponse()
                .getHeaders()
                .setContentType(MediaType.APPLICATION_JSON);

        exchange.getResponse()
                .getHeaders()
                .set(
                        HttpHeaders.WWW_AUTHENTICATE,
                        "Bearer"
                );

        exchange.getResponse()
                .getHeaders()
                .set(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                );

        byte[] body = (
                "{\"status\":401,\"message\":\""
                        + message
                        + "\"}"
        ).getBytes(StandardCharsets.UTF_8);

        DataBuffer buffer =
                exchange.getResponse()
                        .bufferFactory()
                        .wrap(body);

        return exchange.getResponse()
                .writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {

        return -100;
    }
}
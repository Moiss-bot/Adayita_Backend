package com.adayita.caja.config;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Component
public class AccessFilter extends OncePerRequestFilter {

    private static final ZoneId ZONA_PERU =
            ZoneId.of("America/Lima");

    private final JwtParser jwtParser;

    private final ObjectMapper objectMapper;

    public AccessFilter(
            @Value("${jwt.secret}") String secret,
            ObjectMapper objectMapper
    ) {

        SecretKey key = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        this.jwtParser = Jwts.parser()
                .verifyWith(key)
                .build();

        this.objectMapper = objectMapper;
    }

    // RUTAS QUE NO REQUIEREN JWT

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request
    ) {

        String path = request.getServletPath();

        return "OPTIONS".equals(request.getMethod())
                || path.equals("/actuator/health")
                || path.equals("/swagger-ui.html")
                || path.startsWith("/swagger-ui/")
                || path.equals("/api-docs")
                || path.startsWith("/api-docs/");
    }

    // VALIDAR TOKEN JWT

    @Override
    protected void doFilterInternal(

            HttpServletRequest request,

            HttpServletResponse response,

            FilterChain filterChain

    ) throws ServletException, IOException {

        String authorization =
                request.getHeader(
                        HttpHeaders.AUTHORIZATION
                );

        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {

            rechazar(
                    response,
                    "Token de acceso requerido"
            );

            return;
        }

        String token =
                authorization.substring(7);

        try {

            Claims claims = jwtParser
                    .parseSignedClaims(token)
                    .getPayload();

            String username =
                    claims.getSubject();

            String role =
                    claims.get("role", String.class);

            Long usuarioId =
                    claims.get("uid", Long.class);

            Long versionSesion =
                    claims.get("sv", Long.class);

            // VALIDAR USUARIO

            if (username == null
                    || username.isBlank()
                    || username.length() > 50) {

                throw new IllegalArgumentException(
                        "Usuario inválido"
                );
            }

            // VALIDAR IDENTIFICADOR

            if (usuarioId == null
                    || usuarioId <= 0) {

                throw new IllegalArgumentException(
                        "Identificador inválido"
                );
            }

            // VALIDAR VERSION DE SESION

            if (versionSesion == null
                    || versionSesion < 0) {

                throw new IllegalArgumentException(
                        "Versión de sesión inválida"
                );
            }

            // VALIDAR VENCIMIENTO

            if (claims.getExpiration() == null) {

                throw new IllegalArgumentException(
                        "Token sin vencimiento"
                );
            }

            // VALIDAR ROL

            if (!"ROLE_ADMIN".equals(role)
                    && !"ROLE_CAJERO".equals(role)) {

                throw new IllegalArgumentException(
                        "Rol inválido"
                );
            }

            // CREAR AUTENTICACION

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(

                            username,

                            null,

                            List.of(
                                    new SimpleGrantedAuthority(role)
                            )
                    );

            // GUARDAR ID DEL TRABAJADOR

            authentication.setDetails(usuarioId);

            // REGISTRAR CONTEXTO DE SEGURIDAD

            SecurityContext context =
                    SecurityContextHolder.createEmptyContext();

            context.setAuthentication(authentication);

            SecurityContextHolder.setContext(context);

        } catch (JwtException | IllegalArgumentException ex) {

            rechazar(

                    response,

                    "Token vencido o inválido"
            );

            return;
        }

        try {

            filterChain.doFilter(
                    request,
                    response
            );

        } finally {

            SecurityContextHolder.clearContext();
        }
    }

    // RESPUESTA DE ACCESO NO AUTORIZADO

    private void rechazar(
            HttpServletResponse response,
            String mensaje
    ) throws IOException {

        SecurityContextHolder.clearContext();

        response.setStatus(
                HttpServletResponse.SC_UNAUTHORIZED
        );

        response.setContentType(
                MediaType.APPLICATION_JSON_VALUE
        );

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        response.setHeader(
                HttpHeaders.WWW_AUTHENTICATE,
                "Bearer"
        );

        response.setHeader(
                HttpHeaders.CACHE_CONTROL,
                "no-store"
        );

        Map<String, Object> body = Map.of(

                "timestamp",
                OffsetDateTime.now(ZONA_PERU).toString(),

                "status",
                HttpServletResponse.SC_UNAUTHORIZED,

                "error",
                "Unauthorized",

                "message",
                mensaje
        );

        objectMapper.writeValue(

                response.getOutputStream(),

                body
        );
    }
}

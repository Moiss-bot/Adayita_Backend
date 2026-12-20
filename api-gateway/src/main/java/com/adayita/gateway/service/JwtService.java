package com.adayita.gateway.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Service
public class JwtService {

    private final JwtParser jwtParser;

    public JwtService(
            @Value("${jwt.secret}") String secret
    ) {

        SecretKey key = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        this.jwtParser = Jwts.parser()
                .verifyWith(key)
                .build();
    }

    // VALIDAR Y OBTENER CLAIMS

    public Claims parse(String token) {

        Claims claims = jwtParser
                .parseSignedClaims(token)
                .getPayload();

        String username = claims.getSubject();

        String role = claims.get(
                "role",
                String.class
        );

        Long usuarioId = claims.get(
                "uid",
                Long.class
        );

        Long versionSesion = claims.get(
                "sv",
                Long.class
        );

        // VALIDAR USUARIO

        if (username == null
                || username.isBlank()
                || username.length() > 50) {

            throw new IllegalArgumentException(
                    "Usuario inválido"
            );
        }

        // VALIDAR ROL

        if (!"ROLE_ADMIN".equals(role)
                && !"ROLE_CAJERO".equals(role)) {

            throw new IllegalArgumentException(
                    "Rol no autorizado"
            );
        }

        // VALIDAR IDENTIFICADOR

        if (usuarioId == null
                || usuarioId <= 0) {

            throw new IllegalArgumentException(
                    "Identificador de usuario inválido"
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
                    "Token sin fecha de vencimiento"
            );
        }

        return claims;
    }

    // OBTENER ROL

    public String role(String token) {

        return parse(token)
                .get("role", String.class);
    }

    // VALIDAR TOKEN

    public boolean isValid(String token) {

        try {

            parse(token);

            return true;

        } catch (
                JwtException |
                IllegalArgumentException ex
        ) {

            return false;
        }
    }
}
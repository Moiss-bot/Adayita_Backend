package com.adayita.inventario.security;

import io.jsonwebtoken.Claims;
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

    public JwtService(@Value("${jwt.secret}") String secret) {

        SecretKey key = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        this.jwtParser = Jwts.parser()
                .verifyWith(key)
                .build();
    }

    public Claims parse(String token) {

        Claims claims = jwtParser
                .parseSignedClaims(token)
                .getPayload();

        String username = claims.getSubject();
        String role = claims.get("role", String.class);
        Long usuarioId = claims.get("uid", Long.class);
        Long versionSesion = claims.get("sv", Long.class);

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Usuario inválido"
            );
        }

        if (!"ROLE_ADMIN".equals(role)
                && !"ROLE_CAJERO".equals(role)) {

            throw new IllegalArgumentException(
                    "Rol no autorizado"
            );
        }

        if (usuarioId == null || usuarioId <= 0) {
            throw new IllegalArgumentException(
                    "Identificador de usuario inválido"
            );
        }

        if (versionSesion == null || versionSesion < 0) {
            throw new IllegalArgumentException(
                    "Versión de sesión inválida"
            );
        }

        if (claims.getExpiration() == null) {
            throw new IllegalArgumentException(
                    "Token sin fecha de expiración"
            );
        }

        return claims;
    }
}
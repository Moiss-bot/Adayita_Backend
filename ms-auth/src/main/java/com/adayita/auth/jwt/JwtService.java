package com.adayita.auth.jwt;

import com.adayita.auth.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final JwtParser jwtParser;
    private final long expirationMs;
    private final UsuarioRepository usuarios;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration}") long expirationMs,
            UsuarioRepository usuarios) {

        if (expirationMs <= 0) {
            throw new IllegalArgumentException(
                    "La expiración JWT debe ser mayor que cero"
            );
        }

        this.key = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        this.jwtParser = Jwts.parser()
                .verifyWith(key)
                .build();

        this.expirationMs = expirationMs;
        this.usuarios = usuarios;
    }

    public String generateToken(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new IllegalStateException(
                    "Usuario no autenticado"
            );
        }

        var usuario = usuarios
                .findOptionalByUsernameIgnoreCase(
                        authentication.getName()
                )
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Usuario no encontrado"
                        ));

        if (!usuario.isActivo() || usuario.getRol() == null) {
            throw new IllegalStateException(
                    "Usuario no autorizado"
            );
        }

        String role = "ROLE_" + usuario.getRol().name();

        Date now = new Date();

        return Jwts.builder()
                .subject(usuario.getUsername())
                .claim("role", role)
                .claim("uid", usuario.getId())
                .claim("sv", usuario.getVersionSesion())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(key)
                .compact();
    }

    public Claims parse(String token) {

        Claims claims = jwtParser
                .parseSignedClaims(token)
                .getPayload();

        String role = claims.get("role", String.class);

        if (claims.getSubject() == null
                || claims.getSubject().isBlank()
                || claims.getExpiration() == null
                || claims.get("uid", Long.class) == null
                || claims.get("sv", Long.class) == null
                || !("ROLE_ADMIN".equals(role)
                || "ROLE_CAJERO".equals(role))) {

            throw new IllegalArgumentException(
                    "Token JWT inválido"
            );
        }

        return claims;
    }
}
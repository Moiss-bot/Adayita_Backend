package com.adayita.auth.jwt;

import com.adayita.auth.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioRepository users;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UsuarioRepository users) {

        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header != null
                && header.startsWith("Bearer ")
                && SecurityContextHolder.getContext()
                .getAuthentication() == null) {

            try {
                String token = header.substring(7).trim();

                Claims claims = jwtService.parse(token);

                var user = users
                        .findOptionalByUsernameIgnoreCase(claims.getSubject())
                        .orElseThrow(() ->
                                new IllegalStateException("Usuario no encontrado"));

                if (!user.isActivo()) {
                    throw new IllegalStateException("Cuenta inactiva");
                }

                if (!Objects.equals(
                        user.getId(),
                        claims.get("uid", Long.class))) {

                    throw new IllegalStateException("Usuario inválido");
                }

                if (!Objects.equals(
                        user.getVersionSesion(),
                        claims.get("sv", Long.class))) {

                    throw new IllegalStateException("Sesión vencida");
                }

                if (user.getRol() == null) {
                    throw new IllegalStateException("Usuario sin rol");
                }

                String role = "ROLE_" + user.getRol().name();

                if (!role.equals(claims.get("role", String.class))
                        || !user.getUsername().equals(claims.getSubject())) {

                    throw new IllegalStateException("Sesión modificada");
                }

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                user.getUsername(),
                                null,
                                List.of(new SimpleGrantedAuthority(role))
                        );

                SecurityContextHolder.getContext()
                        .setAuthentication(authentication);

            } catch (JwtException |
                     IllegalArgumentException |
                     IllegalStateException ex) {

                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}
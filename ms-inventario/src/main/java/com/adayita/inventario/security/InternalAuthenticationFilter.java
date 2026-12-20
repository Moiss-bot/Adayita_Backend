package com.adayita.inventario.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class InternalAuthenticationFilter
        extends OncePerRequestFilter {

    private final InternalTokenService tokenService;

    public InternalAuthenticationFilter(
            InternalTokenService tokenService
    ) {
        this.tokenService = tokenService;
    }

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request
    ) {

        String ruta = request.getServletPath();

        boolean rutaInterna =
                ruta.matches(
                        "/internal/inventario/[0-9]+/(descontar|reponer)"
                );

        return !rutaInterna
                || !"POST".equals(request.getMethod());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                instanceof Long usuarioId)
                || usuarioId <= 0) {

            responderNoAutorizado(
                    response,
                    "Token de acceso requerido"
            );

            return;
        }

        boolean rolValido = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        "ROLE_ADMIN".equals(authority.getAuthority())
                                || "ROLE_CAJERO".equals(
                                authority.getAuthority()
                        )
                );

        if (!rolValido) {

            responderNoAutorizado(
                    response,
                    "Usuario no autorizado"
            );

            return;
        }

        String token = request.getHeader(
                "X-Internal-Token"
        );

        if (!tokenService.validar(token)) {

            responderNoAutorizado(
                    response,
                    "Autenticación interna requerida"
            );

            return;
        }

        List<GrantedAuthority> autoridades =
                new ArrayList<>(
                        authentication.getAuthorities()
                );

        autoridades.add(
                new SimpleGrantedAuthority(
                        "ROLE_SERVICE_VENTAS"
                )
        );

        UsernamePasswordAuthenticationToken authInterna =
                new UsernamePasswordAuthenticationToken(
                        usuarioId,
                        null,
                        autoridades
                );

        authInterna.setDetails(
                authentication.getDetails()
        );

        SecurityContextHolder.getContext()
                .setAuthentication(authInterna);

        try {

            filterChain.doFilter(request, response);

        } finally {

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);
        }
    }

    private void responderNoAutorizado(
            HttpServletResponse response,
            String mensaje
    ) throws IOException {

        SecurityContextHolder.clearContext();

        response.setStatus(
                HttpServletResponse.SC_UNAUTHORIZED
        );

        response.setContentType("application/json");

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        response.getWriter().write(
                "{\"status\":401,\"message\":\""
                        + mensaje + "\"}"
        );
    }
}
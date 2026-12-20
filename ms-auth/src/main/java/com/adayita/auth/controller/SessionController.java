package com.adayita.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Sesiones")
public class SessionController {

    public record Session(
            String username,
            String rol
    ) {}

    @GetMapping("/me")
    @Operation(summary = "Consultar sesión actual")
    @SecurityRequirement(name = "bearerAuth")
    public Session me(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Sesión no válida"
            );
        }

        String rol = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(value ->
                        value.equals("ROLE_ADMIN")
                                || value.equals("ROLE_CAJERO"))
                .findFirst()
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Rol no autorizado"
                        ))
                .substring(5);

        return new Session(
                authentication.getName(),
                rol
        );
    }
}
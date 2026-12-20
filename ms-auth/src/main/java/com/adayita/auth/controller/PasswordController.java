package com.adayita.auth.controller;

import com.adayita.auth.model.Rol;
import com.adayita.auth.repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Contraseñas")
public class PasswordController {

    private final UsuarioRepository users;
    private final PasswordEncoder encoder;

    public PasswordController(
            UsuarioRepository users,
            PasswordEncoder encoder) {

        this.users = users;
        this.encoder = encoder;
    }

    public record PasswordRequest(

            @NotBlank
            @Size(max = 72)
            String currentPassword,

            @NotBlank
            @Size(min = 10, max = 72)
            String newPassword

    ) {}

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cambiar contraseña del administrador")
    @SecurityRequirement(name = "bearerAuth")
    @Transactional
    public void change(
            Authentication auth,
            @Valid @RequestBody PasswordRequest body) {

        if (auth == null || !auth.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Sesión no válida"
            );
        }

        users.bloquearUsuarios();

        var user = users
                .findOptionalByUsernameIgnoreCase(auth.getName())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Usuario no encontrado"
                        ));

        if (!user.isActivo()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Cuenta inactiva"
            );
        }

        if (user.getRol() != Rol.ADMIN) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el administrador puede cambiar contraseñas"
            );
        }

        if (body.currentPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72
                || body.newPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña no debe superar los 72 bytes"
            );
        }

        if (!encoder.matches(
                body.currentPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Contraseña actual incorrecta"
            );
        }

        if (encoder.matches(
                body.newPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Elija una contraseña diferente"
            );
        }

        user.setPassword(
                encoder.encode(body.newPassword())
        );

        user.invalidarSesiones();

        users.save(user);
    }
}
package com.adayita.auth.controller;

import com.adayita.auth.dto.ActualizarUsuarioDTO;
import com.adayita.auth.dto.AuthResponse;
import com.adayita.auth.dto.LoginRequest;
import com.adayita.auth.dto.UsuarioDTO;
import com.adayita.auth.jwt.JwtService;
import com.adayita.auth.model.Usuario;
import com.adayita.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación y usuarios")
public class AuthController {

    private final JwtService jwtService;
    private final AuthService authService;
    private final AuthenticationManager authenticationManager;

    public AuthController(
            JwtService jwtService,
            AuthService authService,
            AuthenticationManager authenticationManager) {

        this.jwtService = jwtService;
        this.authService = authService;
        this.authenticationManager = authenticationManager;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión y obtener JWT")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest request) {

        Authentication authentication;

        try {

            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername().trim(),
                            request.getPassword()
                    )
            );

        } catch (AuthenticationException ex) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Credenciales incorrectas o cuenta no disponible"
            );
        }

        String token = jwtService.generateToken(authentication);

        var claims = jwtService.parse(token);

        String role = claims.get("role", String.class)
                .substring(5);

        return new AuthResponse(
                token,
                claims.getSubject(),
                role
        );
    }

    @PostMapping("/usuarios")
    @Operation(summary = "Registrar trabajador")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Usuario> crearUsuario(
            @Valid @RequestBody UsuarioDTO dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.registrarUsuario(dto));
    }

    @GetMapping("/usuarios")
    @Operation(summary = "Listar trabajadores activos")
    @SecurityRequirement(name = "bearerAuth")
    public List<Usuario> listarUsuarios() {

        return authService.listarUsuarios();
    }

    @GetMapping("/usuarios/inactivos")
    @Operation(summary = "Listar trabajadores inactivos")
    @SecurityRequirement(name = "bearerAuth")
    public List<Usuario> listarUsuariosInactivos() {

        return authService.listarUsuariosInactivos();
    }

    @GetMapping("/usuarios/{id}")
    @Operation(summary = "Obtener trabajador")
    @SecurityRequirement(name = "bearerAuth")
    public Usuario obtenerUsuario(@PathVariable Long id) {

        return authService.obtenerUsuario(id);
    }

    @PutMapping("/usuarios/{id}")
    @Operation(summary = "Actualizar trabajador")
    @SecurityRequirement(name = "bearerAuth")
    public Usuario actualizarUsuario(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarUsuarioDTO dto) {

        return authService.actualizarUsuario(id, dto);
    }

    @DeleteMapping("/usuarios/{id}")
    @Operation(summary = "Eliminar trabajador de forma lógica")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> eliminarUsuario(
            @PathVariable Long id) {

        authService.eliminarUsuario(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/usuarios/{id}/reactivar")
    @Operation(summary = "Restaurar trabajador")
    @SecurityRequirement(name = "bearerAuth")
    public Usuario reactivar(@PathVariable Long id) {

        return authService.reactivarUsuario(id);
    }
}
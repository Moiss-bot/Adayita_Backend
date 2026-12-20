package com.adayita.ventas.controller;

import com.adayita.ventas.dto.AbrirJornadaRequest;
import com.adayita.ventas.dto.CerrarJornadaRequest;
import com.adayita.ventas.dto.JornadaVentaResponse;

import com.adayita.ventas.service.JornadaVentaService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/internal/ventas/jornadas")
public class JornadaVentaController {

    private final JornadaVentaService service;

    private final String internalToken;

    public JornadaVentaController(
            JornadaVentaService service,
            @Value("${caja.internal.token:}")
            String internalToken
    ) {
        this.service = service;
        this.internalToken = internalToken;
    }

    // ABRIR JORNADA

    @PostMapping("/abrir")
    public JornadaVentaResponse abrir(

            @RequestHeader(
                    value = "X-Caja-Internal-Token",
                    required = false
            )
            String token,

            Authentication authentication,

            @Valid
            @RequestBody
            AbrirJornadaRequest request

    ) {

        validarAcceso(
                token,
                authentication
        );

        return service.abrir(request);
    }

    // CERRAR JORNADA

    @PostMapping("/{cajaId}/cerrar")
    public JornadaVentaResponse cerrar(

            @PathVariable Long cajaId,

            @RequestHeader(
                    value = "X-Caja-Internal-Token",
                    required = false
            )
            String token,

            Authentication authentication,

            @Valid
            @RequestBody
            CerrarJornadaRequest request

    ) {

        validarAcceso(
                token,
                authentication
        );

        return service.cerrar(
                cajaId,
                request
        );
    }

    // CONSULTAR JORNADA

    @GetMapping("/{cajaId}")
    public JornadaVentaResponse consultar(

            @PathVariable Long cajaId,

            @RequestHeader(
                    value = "X-Caja-Internal-Token",
                    required = false
            )
            String token,

            Authentication authentication

    ) {

        validarAcceso(
                token,
                authentication
        );

        return service.consultar(cajaId);
    }

    // VALIDAR ACCESO INTERNO

    private void validarAcceso(
            String token,
            Authentication authentication
    ) {

        if (internalToken == null
                || internalToken.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "La comunicación interna con caja no está configurada"
            );
        }

        if (token == null
                || token.isBlank()
                || !MessageDigest.isEqual(
                internalToken.getBytes(
                        StandardCharsets.UTF_8
                ),
                token.getBytes(
                        StandardCharsets.UTF_8
                )
        )) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Autenticación interna requerida"
            );
        }

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado"
            );
        }

        boolean permitido =
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                "ROLE_ADMIN".equals(
                                        authority.getAuthority()
                                )
                                        || "ROLE_CAJERO".equals(
                                        authority.getAuthority()
                                )
                        );

        if (!permitido) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tiene permisos para realizar esta operación"
            );
        }
    }
}
package com.adayita.inventario.controller;

import com.adayita.inventario.dto.CierreInventarioRequest;
import com.adayita.inventario.dto.DescuentoStockRequest;
import com.adayita.inventario.dto.InventarioInicialRequest;
import com.adayita.inventario.dto.MovimientoInventarioResponse;
import com.adayita.inventario.dto.ReposicionStockRequest;

import com.adayita.inventario.service.InventarioService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/internal/inventario")
public class InventarioInternoController {

    private final InventarioService inventarioService;

    private final String cajaInternalToken;

    public InventarioInternoController(

            InventarioService inventarioService,

            @Value("${caja.inventario-token:}")
            String cajaInternalToken

    ) {

        this.inventarioService = inventarioService;

        this.cajaInternalToken = cajaInternalToken;
    }

    // REGISTRAR INVENTARIO INICIAL DESDE MS-CAJA

    @PostMapping("/inicial")
    public ResponseEntity<MovimientoInventarioResponse>
    registrarInicial(

            @Valid
            @RequestBody
            InventarioInicialRequest request,

            @RequestHeader(
                    value = "X-Caja-Internal-Token",
                    required = false
            )
            String token,

            Authentication authentication
    ) {

        validarAccesoCaja(
                token,
                authentication
        );

        MovimientoInventarioResponse response =
                inventarioService.registrarInicial(

                        request,

                        obtenerUsuarioId(authentication)
                );

        return ResponseEntity.status(
                HttpStatus.CREATED
        ).body(response);
    }

    // CERRAR INVENTARIO DESDE MS-CAJA

    @PostMapping("/{id}/cierre")
    public MovimientoInventarioResponse cerrarInventario(

            @PathVariable Long id,

            @Valid
            @RequestBody
            CierreInventarioRequest request,

            @RequestHeader(
                    value = "X-Caja-Internal-Token",
                    required = false
            )
            String token,

            Authentication authentication
    ) {

        validarAccesoCaja(
                token,
                authentication
        );

        return inventarioService.cerrarInventario(

                id,

                request,

                obtenerUsuarioId(authentication)
        );
    }

    // DESCONTAR STOCK POR VENTA

    @PostMapping("/{id}/descontar")
    public MovimientoInventarioResponse descontarStock(

            @PathVariable Long id,

            @Valid
            @RequestBody
            DescuentoStockRequest request,

            Authentication authentication
    ) {

        return inventarioService.descontarStock(

                id,

                request,

                obtenerUsuarioId(authentication)
        );
    }

    // REPONER STOCK POR ANULACION

    @PostMapping("/{id}/reponer")
    public MovimientoInventarioResponse reponerStock(

            @PathVariable Long id,

            @Valid
            @RequestBody
            ReposicionStockRequest request,

            Authentication authentication
    ) {

        return inventarioService.reponerStock(

                id,

                request,

                obtenerUsuarioId(authentication)
        );
    }

    // VALIDAR COMUNICACION INTERNA CON CAJA

    private void validarAccesoCaja(

            String token,

            Authentication authentication
    ) {

        if (cajaInternalToken == null
                || cajaInternalToken.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "La comunicación interna con caja no está configurada"
            );
        }

        if (token == null
                || token.isBlank()
                || !MessageDigest.isEqual(

                cajaInternalToken.getBytes(
                        StandardCharsets.UTF_8
                ),

                token.getBytes(
                        StandardCharsets.UTF_8
                )
        )) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Autenticación interna de caja requerida"
            );
        }

        obtenerUsuarioId(authentication);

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
                    "No tienes permisos para realizar esta operación"
            );
        }
    }

    // OBTENER TRABAJADOR AUTENTICADO

    private Long obtenerUsuarioId(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                instanceof Long usuarioId)
                || usuarioId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar al trabajador"
            );
        }

        return usuarioId;
    }
}
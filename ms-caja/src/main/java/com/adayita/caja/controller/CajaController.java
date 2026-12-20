package com.adayita.caja.controller;

import com.adayita.caja.dto.AperturaCajaRequest;
import com.adayita.caja.dto.CajaResponse;
import com.adayita.caja.dto.CierreCajaRequest;
import com.adayita.caja.dto.ResumenCajaResponse;

import com.adayita.caja.service.CajaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/caja")
@Tag(
        name = "Caja",
        description = "Apertura, cierre y control de caja"
)
@PreAuthorize("hasAnyRole('ADMIN', 'CAJERO')")
public class CajaController {

    private final CajaService service;

    public CajaController(
            CajaService service
    ) {

        this.service = service;
    }

    // ABRIR CAJA

    @PostMapping("/apertura")
    @Operation(summary = "Abrir caja, inventario y jornada de ventas")
    public ResponseEntity<CajaResponse> abrirCaja(

            @Valid
            @RequestBody
            AperturaCajaRequest request,

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            Authentication authentication
    ) {

        CajaResponse response =
                service.abrirCaja(

                        request,

                        obtenerUsuarioId(authentication),

                        authentication.getName(),

                        authorization
                );

        return ResponseEntity.status(
                HttpStatus.CREATED
        ).body(response);
    }

    // CERRAR CAJA

    @PostMapping("/{id}/cierre")
    @Operation(summary = "Cerrar caja, ventas e inventario")
    public CajaResponse cerrarCaja(

            @PathVariable Long id,

            @Valid
            @RequestBody
            CierreCajaRequest request,

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            Authentication authentication
    ) {

        return service.cerrarCaja(

                id,

                request,

                obtenerUsuarioId(authentication),

                authentication.getName(),

                authorization
        );
    }

    // CONSULTAR CAJA ACTUAL

    @GetMapping("/actual")
    @Operation(summary = "Consultar caja activa")
    public CajaResponse obtenerActual() {

        return service.obtenerActual();
    }

    // CONSULTAR CAJA POR ID

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar caja por ID")
    public CajaResponse obtenerPorId(

            @PathVariable Long id
    ) {

        return service.obtenerPorId(id);
    }

    // CONSULTAR CAJA POR FECHA

    @GetMapping("/fecha/{fecha}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar caja por fecha")
    public CajaResponse obtenerPorFecha(

            @PathVariable
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha
    ) {

        return service.obtenerPorFecha(fecha);
    }

    // LISTAR HISTORIAL DE CAJAS

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar historial de cajas")
    public List<CajaResponse> listarCajas(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate desde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate hasta
    ) {

        return service.listarCajas(
                desde,
                hasta
        );
    }

    // CONSULTAR RESUMEN DE CAJA

    @GetMapping("/{id}/resumen")
    @Operation(summary = "Consultar resumen y cuadre de caja")
    public ResumenCajaResponse consultarResumen(

            @PathVariable Long id,

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            Authentication authentication
    ) {

        validarAccesoCaja(
                id,
                authentication
        );

        return service.consultarResumen(

                id,

                authorization
        );
    }

    // VALIDAR ACCESO A CAJA

    private void validarAccesoCaja(
            Long cajaId,
            Authentication authentication
    ) {

        obtenerUsuarioId(authentication);

        boolean administrador =
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                "ROLE_ADMIN".equals(
                                        authority.getAuthority()
                                )
                        );

        if (administrador) {
            return;
        }

        CajaResponse actual =
                service.obtenerActual();

        if (!Objects.equals(
                actual.id(),
                cajaId
        )) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos para consultar esta caja"
            );
        }
    }

    // OBTENER ID DEL TRABAJADOR AUTENTICADO

    private Long obtenerUsuarioId(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getDetails() instanceof Long usuarioId)
                || usuarioId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Trabajador no identificado"
            );
        }

        return usuarioId;
    }
}
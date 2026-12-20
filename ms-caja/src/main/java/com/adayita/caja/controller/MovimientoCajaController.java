package com.adayita.caja.controller;

import com.adayita.caja.dto.CajaResponse;
import com.adayita.caja.dto.MovimientoCajaRequest;
import com.adayita.caja.dto.MovimientoCajaResponse;

import com.adayita.caja.model.TipoMovimientoCaja;

import com.adayita.caja.service.CajaService;
import com.adayita.caja.service.MovimientoCajaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/caja/{cajaId}/movimientos")
@Tag(
        name = "Movimientos de caja",
        description = "Registro de ingresos y egresos manuales"
)
@PreAuthorize("hasAnyRole('ADMIN', 'CAJERO')")
public class MovimientoCajaController {

    private final MovimientoCajaService service;
    private final CajaService cajaService;

    public MovimientoCajaController(
            MovimientoCajaService service,
            CajaService cajaService
    ) {

        this.service = service;
        this.cajaService = cajaService;
    }

    // REGISTRAR INGRESO O EGRESO

    @PostMapping
    @Operation(summary = "Registrar movimiento manual de efectivo")
    public ResponseEntity<MovimientoCajaResponse> registrar(

            @PathVariable Long cajaId,

            @Valid
            @RequestBody
            MovimientoCajaRequest request,

            Authentication authentication
    ) {

        MovimientoCajaResponse response =
                service.registrarMovimiento(

                        cajaId,

                        request,

                        obtenerUsuarioId(authentication),

                        authentication.getName()
                );

        return ResponseEntity.status(
                HttpStatus.CREATED
        ).body(response);
    }

    // LISTAR MOVIMIENTOS

    @GetMapping
    @Operation(summary = "Consultar movimientos de caja")
    public List<MovimientoCajaResponse> listar(

            @PathVariable Long cajaId,

            @RequestParam(required = false)
            TipoMovimientoCaja tipo,

            Authentication authentication
    ) {

        validarAccesoCaja(
                cajaId,
                authentication
        );

        if (tipo == null) {

            return service.listarPorCaja(
                    cajaId
            );
        }

        return service.listarPorTipo(
                cajaId,
                tipo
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
                cajaService.obtenerActual();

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

    // OBTENER ID DEL TRABAJADOR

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
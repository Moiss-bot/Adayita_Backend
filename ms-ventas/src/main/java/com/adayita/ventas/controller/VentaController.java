package com.adayita.ventas.controller;

import com.adayita.ventas.dto.AnularVentaRequest;
import com.adayita.ventas.dto.CrearVentaRequest;
import com.adayita.ventas.dto.VentaResponse;
import com.adayita.ventas.service.VentaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ventas")
@Tag(name = "Ventas")
@Validated
@PreAuthorize("hasAnyRole('ADMIN', 'CAJERO')")
public class VentaController {

    private final VentaService ventaService;

    public VentaController(
            VentaService ventaService
    ) {
        this.ventaService = ventaService;
    }

    // REGISTRAR VENTA

    @PostMapping
    @Operation(summary = "Registrar una venta")
    public ResponseEntity<VentaResponse> crearVenta(
            @Valid @RequestBody CrearVentaRequest request,
            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,
            Authentication authentication
    ) {

        Long usuarioId = obtenerUsuarioId(
                authentication
        );

        String usuarioNombre = obtenerUsuarioNombre(
                authentication
        );

        VentaResponse venta =
                ventaService.crearVenta(
                        request,
                        usuarioId,
                        usuarioNombre,
                        authorization
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(venta);
    }

    // LISTAR VENTAS

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar todas las ventas")
    public List<VentaResponse> listarVentas() {

        return ventaService.listarVentas();
    }

    // OBTENER VENTA POR ID

    @GetMapping("/{id:[0-9]+}")
    @Operation(summary = "Consultar una venta")
    public VentaResponse obtenerVenta(
            @PathVariable @Positive Long id
    ) {

        return ventaService.obtenerVenta(id);
    }

    // LISTAR VENTAS POR CLIENTE

    @GetMapping("/cliente/{clienteId}")
    @Operation(summary = "Consultar ventas de un cliente")
    public List<VentaResponse> listarPorCliente(
            @PathVariable @Positive Long clienteId
    ) {

        return ventaService.listarPorCliente(
                clienteId
        );
    }

    // LISTAR VENTAS POR TRABAJADOR

    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar ventas por trabajador")
    public List<VentaResponse> listarPorUsuario(
            @PathVariable @Positive Long usuarioId
    ) {

        return ventaService.listarPorUsuario(
                usuarioId
        );
    }

    // LISTAR MIS VENTAS

    @GetMapping("/mis-ventas")
    @Operation(summary = "Consultar mis ventas")
    public List<VentaResponse> listarMisVentas(
            Authentication authentication
    ) {

        Long usuarioId =
                obtenerUsuarioId(authentication);

        return ventaService.listarPorUsuario(
                usuarioId
        );
    }

    // LISTAR VENTAS PENDIENTES DE PAGO

    @GetMapping("/pendientes")
    @Operation(summary = "Consultar ventas con deuda")
    public List<VentaResponse> listarPendientes() {

        return ventaService.listarPendientes();
    }

    // LISTAR DEUDAS POR CLIENTE

    @GetMapping("/cliente/{clienteId}/pendientes")
    @Operation(summary = "Consultar deudas de un cliente")
    public List<VentaResponse> listarPendientesPorCliente(
            @PathVariable @Positive Long clienteId
    ) {

        return ventaService.listarPendientesPorCliente(
                clienteId
        );
    }

    // CONSULTAR OPERACION IDEMPOTENTE

    @GetMapping("/operacion/{operationKey}")
    @Operation(summary = "Consultar una operación de venta")
    public VentaResponse obtenerPorOperationKey(
            @PathVariable UUID operationKey,
            Authentication authentication
    ) {

        Long usuarioId =
                obtenerUsuarioId(authentication);

        return ventaService.obtenerPorOperationKey(
                operationKey,
                usuarioId
        );
    }

    // ANULAR VENTA

    @PutMapping("/{id:[0-9]+}/anular")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Anular una venta")
    public VentaResponse anularVenta(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AnularVentaRequest request,
            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,
            Authentication authentication
    ) {

        Long usuarioId =
                obtenerUsuarioId(authentication);

        String usuarioNombre =
                obtenerUsuarioNombre(authentication);

        return ventaService.anularVenta(
                id,
                request,
                usuarioId,
                usuarioNombre,
                authorization
        );
    }

    // OBTENER ID DEL USUARIO AUTENTICADO

    private Long obtenerUsuarioId(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado"
            );
        }

        if (!(authentication.getDetails()
                instanceof Long usuarioId)
                || usuarioId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Identificador de usuario inválido"
            );
        }

        return usuarioId;
    }

    // OBTENER NOMBRE DEL USUARIO AUTENTICADO

    private String obtenerUsuarioNombre(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado"
            );
        }

        return authentication.getName();
    }
}
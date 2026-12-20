package com.adayita.inventario.controller;

import com.adayita.inventario.dto.*;
import com.adayita.inventario.service.InventarioService;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/inventario")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(
            InventarioService inventarioService
    ) {
        this.inventarioService = inventarioService;
    }

    // CONSULTAR INVENTARIO ACTUAL

    @GetMapping("/actual")
    public InventarioResponse obtenerActual() {

        return inventarioService.obtenerActual();
    }

    // CONSULTAR INVENTARIO POR ID

    @GetMapping("/{id}")
    public InventarioResponse obtenerPorId(
            @PathVariable Long id
    ) {

        return inventarioService.obtenerPorId(id);
    }

    // CONSULTAR INVENTARIO POR FECHA

    @GetMapping("/fecha/{fecha}")
    public InventarioResponse obtenerPorFecha(

            @PathVariable
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate fecha
    ) {

        return inventarioService.obtenerPorFecha(fecha);
    }

    // LISTAR HISTORIAL DE INVENTARIOS

    @GetMapping
    public List<InventarioResponse> listar(

            @RequestParam(required = false)
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate desde,

            @RequestParam(required = false)
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate hasta
    ) {

        return inventarioService.listar(
                desde,
                hasta
        );
    }

    // AGREGAR PRODUCCION ADICIONAL

    @PostMapping("/{id}/produccion")
    public MovimientoInventarioResponse agregarProduccion(

            @PathVariable Long id,

            @Valid
            @RequestBody
            ProduccionAdicionalRequest request,

            Authentication authentication
    ) {

        return inventarioService.agregarProduccion(

                id,

                request,

                obtenerUsuarioId(authentication)
        );
    }

    // REALIZAR AJUSTES MANUALES

    @PostMapping("/{id}/ajustes")
    public MovimientoInventarioResponse ajustarInventario(

            @PathVariable Long id,

            @Valid
            @RequestBody
            AjusteInventarioRequest request,

            Authentication authentication
    ) {

        return inventarioService.ajustarInventario(

                id,

                request,

                obtenerUsuarioId(authentication)
        );
    }

    // HISTORIAL DE MOVIMIENTOS

    @GetMapping("/{id}/movimientos")
    public List<MovimientoInventarioResponse> listarMovimientos(

            @PathVariable Long id
    ) {

        return inventarioService.listarMovimientos(id);
    }

    // MOVIMIENTOS POR TRABAJADOR

    @GetMapping("/movimientos/usuario/{usuarioId}")
    public List<MovimientoInventarioResponse>
    listarMovimientosPorUsuario(

            @PathVariable Long usuarioId
    ) {

        return inventarioService
                .listarMovimientosPorUsuario(usuarioId);
    }

    // MOVIMIENTOS POR VENTA

    @GetMapping("/movimientos/venta/{ventaId}")
    public List<MovimientoInventarioResponse>
    listarMovimientosPorVenta(

            @PathVariable Long ventaId
    ) {

        return inventarioService
                .listarMovimientosPorVenta(ventaId);
    }

    // OBTENER USUARIO AUTENTICADO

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
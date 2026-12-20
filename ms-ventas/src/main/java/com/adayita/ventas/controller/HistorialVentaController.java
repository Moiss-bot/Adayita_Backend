package com.adayita.ventas.controller;

import com.adayita.ventas.dto.HistorialVentas;
import com.adayita.ventas.model.EstadoPago;
import com.adayita.ventas.model.MetodoPago;
import com.adayita.ventas.service.HistorialVentaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/ventas/historial")
@Tag(name = "Historial de ventas")
@Validated
@PreAuthorize("hasRole('ADMIN')")
public class HistorialVentaController {

    private final HistorialVentaService historialService;

    public HistorialVentaController(
            HistorialVentaService historialService
    ) {
        this.historialService = historialService;
    }

    // CONSULTAR HISTORIAL CON FILTROS

    @GetMapping
    @Operation(summary = "Consultar historial de ventas")
    public HistorialVentas consultarHistorial(

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate desde,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate hasta,

            @RequestParam(required = false)
            @Positive
            Long clienteId,

            @RequestParam(required = false)
            @Positive
            Long usuarioId,

            @RequestParam(required = false)
            @Positive
            Long productoId,

            @RequestParam(required = false)
            MetodoPago metodoPago,

            @RequestParam(required = false)
            EstadoPago estadoPago,

            @RequestParam(defaultValue = "0")
            @Min(0)
            int pagina,

            @RequestParam(defaultValue = "10")
            @Min(1)
            @Max(100)
            int tamano
    ) {

        return historialService.consultarHistorial(
                desde,
                hasta,
                clienteId,
                usuarioId,
                productoId,
                metodoPago,
                estadoPago,
                pagina,
                tamano
        );
    }

    // CONSULTAR HISTORIAL POR PERIODO

    @GetMapping("/periodo")
    @Operation(summary = "Consultar ventas de hoy, 7, 15 o 30 días")
    public HistorialVentas consultarPorPeriodo(

            @RequestParam(defaultValue = "1")
            @Min(1)
            @Max(30)
            int dias,

            @RequestParam(defaultValue = "0")
            @Min(0)
            int pagina,

            @RequestParam(defaultValue = "10")
            @Min(1)
            @Max(100)
            int tamano
    ) {

        return historialService.consultarPorPeriodo(
                dias,
                pagina,
                tamano
        );
    }
}
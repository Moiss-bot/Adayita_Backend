package com.adayita.ventas.controller;

import com.adayita.ventas.model.EstadoPago;
import com.adayita.ventas.model.MetodoPago;
import com.adayita.ventas.service.ExcelVentaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.constraints.Positive;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/ventas/exportar")
@Tag(name = "Exportación de ventas")
@Validated
@PreAuthorize("hasRole('ADMIN')")
public class ExcelVentaController {

    private static final MediaType EXCEL_MEDIA_TYPE =
            MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            );

    private final ExcelVentaService excelVentaService;

    public ExcelVentaController(
            ExcelVentaService excelVentaService
    ) {
        this.excelVentaService = excelVentaService;
    }

    // EXPORTAR REPORTE DE VENTAS

    @GetMapping("/excel")
    @Operation(summary = "Exportar reporte de ventas a Excel")
    public ResponseEntity<byte[]> exportarExcel(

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
            EstadoPago estadoPago
    ) {

        byte[] archivo =
                excelVentaService.exportarVentas(
                        desde,
                        hasta,
                        clienteId,
                        usuarioId,
                        productoId,
                        metodoPago,
                        estadoPago
                );

        String nombreArchivo =
                "Reporte_Ventas_Adayita_"
                        + desde
                        + "_al_"
                        + hasta
                        + ".xlsx";

        ContentDisposition disposition =
                ContentDisposition.attachment()
                        .filename(nombreArchivo)
                        .build();

        return ResponseEntity.ok()
                .contentType(EXCEL_MEDIA_TYPE)
                .contentLength(archivo.length)
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )
                .header(
                        "X-Content-Type-Options",
                        "nosniff"
                )
                .body(archivo);
    }
}
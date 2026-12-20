package com.adayita.caja.client;

import com.adayita.caja.dto.CierreInventarioRequest;
import com.adayita.caja.dto.InventarioDTO;
import com.adayita.caja.dto.InventarioInicialRequest;
import com.adayita.caja.dto.InventarioOperacionDTO;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@FeignClient(name = "ms-inventario")
public interface InventarioClient {

    // CONSULTAR INVENTARIO ACTUAL

    @GetMapping("/api/inventario/actual")
    InventarioDTO obtenerInventarioActual(

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization
    );

    // CONSULTAR INVENTARIO POR ID

    @GetMapping("/api/inventario/{id}")
    InventarioDTO obtenerInventario(

            @PathVariable("id")
            Long inventarioId,

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization
    );

    // CONSULTAR INVENTARIO POR FECHA

    @GetMapping("/api/inventario/fecha/{fecha}")
    InventarioDTO obtenerPorFecha(

            @PathVariable("fecha")
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate fecha,

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization
    );

    // ABRIR INVENTARIO

    @PostMapping("/internal/inventario/inicial")
    InventarioOperacionDTO registrarInicial(

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            @RequestHeader("X-Caja-Internal-Token")
            String internalToken,

            @RequestBody
            InventarioInicialRequest request
    );

    // CERRAR INVENTARIO

    @PostMapping("/internal/inventario/{id}/cierre")
    InventarioOperacionDTO cerrarInventario(

            @PathVariable("id")
            Long inventarioId,

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            @RequestHeader("X-Caja-Internal-Token")
            String internalToken,

            @RequestBody
            CierreInventarioRequest request
    );

    @PostMapping("/internal/inventario/{id}/reabrir")
    InventarioDTO reabrirInventario(
            @PathVariable("id") Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestHeader("X-Caja-Internal-Token") String internalToken,
            @RequestBody com.adayita.caja.dto.ReaperturaInternaRequest request
    );
}

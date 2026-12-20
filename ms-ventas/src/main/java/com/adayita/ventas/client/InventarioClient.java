package com.adayita.ventas.client;

import com.adayita.ventas.dto.DescuentoStockRequest;
import com.adayita.ventas.dto.InventarioDTO;
import com.adayita.ventas.dto.InventarioOperacionDTO;
import com.adayita.ventas.dto.ReposicionStockRequest;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "ms-inventario")
public interface InventarioClient {

    @GetMapping("/api/inventario/actual")
    InventarioDTO obtenerInventarioActual(
            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization
    );

    @GetMapping("/api/inventario/{id}")
    InventarioDTO obtenerInventario(
            @PathVariable("id") Long inventarioId,
            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization
    );

    @PostMapping("/internal/inventario/{id}/descontar")
    InventarioOperacionDTO descontarStock(
            @PathVariable("id") Long inventarioId,

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            @RequestHeader("X-Internal-Token")
            String internalToken,

            @RequestBody DescuentoStockRequest request
    );

    @PostMapping("/internal/inventario/{id}/reponer")
    InventarioOperacionDTO reponerStock(
            @PathVariable("id") Long inventarioId,

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            @RequestHeader("X-Internal-Token")
            String internalToken,

            @RequestBody ReposicionStockRequest request
    );
}
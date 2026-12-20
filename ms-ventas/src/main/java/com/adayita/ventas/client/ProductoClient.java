package com.adayita.ventas.client;

import com.adayita.ventas.dto.ProductoDTO;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "ms-producto")
public interface ProductoClient {

    @GetMapping("/api/productos/{id}")
    ProductoDTO obtenerProducto(
            @PathVariable("id") Long productoId,
            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization
    );
}
package com.adayita.ventas.client;

import com.adayita.ventas.dto.ClienteDTO;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "ms-cliente")
public interface ClienteClient {

    @GetMapping("/api/clientes/{id}")
    ClienteDTO obtenerCliente(
            @PathVariable("id") Long clienteId,
            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization
    );
}
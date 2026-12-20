package com.adayita.inventario.controller;

import com.adayita.inventario.dto.*;
import com.adayita.inventario.service.ReaperturaInventarioService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/internal/inventario")
public class ReaperturaInventarioController {
    private final ReaperturaInventarioService service;
    private final String token;
    public ReaperturaInventarioController(ReaperturaInventarioService service, @Value("${caja.inventario-token:}") String token) {
        this.service=service;
        this.token=token;
    }
    @PostMapping("/{id}/reabrir")
    public InventarioResponse reabrir(@PathVariable Long id,
            @RequestHeader(value="X-Caja-Internal-Token",required=false) String recibido,
            Authentication authentication, @Valid @RequestBody ReaperturaInternaRequest request) {
        if (token==null || token.isBlank())
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Comunicación interna no configurada");
        if (recibido==null || !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),recibido.getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Autenticación interna requerida");
        if (authentication==null || !authentication.isAuthenticated() ||
                authentication.getAuthorities().stream().noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Solo el administrador puede reabrir");
        if (!(authentication.getPrincipal() instanceof Long usuarioId) || usuarioId <= 0)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Trabajador no identificado");

        return service.reabrir(id,request, usuarioId);
    }
}

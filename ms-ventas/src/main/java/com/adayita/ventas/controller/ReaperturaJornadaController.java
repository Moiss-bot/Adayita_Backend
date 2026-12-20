package com.adayita.ventas.controller;

import com.adayita.ventas.dto.*;
import com.adayita.ventas.service.ReaperturaJornadaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/internal/ventas/jornadas")
public class ReaperturaJornadaController {
    private final ReaperturaJornadaService service;
    private final String token;
    public ReaperturaJornadaController(ReaperturaJornadaService service, @Value("${caja.internal.token:}") String token) {
        this.service=service;
        this.token=token;
    }
    @PostMapping("/{id}/reabrir")
    public JornadaVentaResponse reabrir(@PathVariable Long id,
            @RequestHeader(value="X-Caja-Internal-Token",required=false) String recibido,
            Authentication authentication, @Valid @RequestBody ReaperturaInternaRequest request) {
        if (token==null || token.isBlank())
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Comunicación interna no configurada");
        if (recibido==null || !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),recibido.getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Autenticación interna requerida");
        if (authentication==null || !authentication.isAuthenticated() ||
                authentication.getAuthorities().stream().noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Solo el administrador puede reabrir");

        return service.reabrir(id,request);
    }
}

package com.adayita.caja.controller;

import com.adayita.caja.dto.*;
import com.adayita.caja.service.ReaperturaCajaService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/caja")
@PreAuthorize("hasRole('ADMIN')")
public class ReaperturaCajaController {
    private final ReaperturaCajaService service;
    public ReaperturaCajaController(ReaperturaCajaService service) {this.service=service;}
    @PostMapping("/{id}/reapertura")
    public CajaResponse reabrir(@PathVariable Long id, @Valid @RequestBody ReabrirCajaRequest request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization, Authentication authentication) {
        if (authentication==null || !authentication.isAuthenticated() ||
                !(authentication.getDetails() instanceof Long usuarioId) || usuarioId<=0)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Trabajador no identificado");
        return service.reabrir(id,request,usuarioId,authentication.getName(),authorization);
    }
    @GetMapping("/{id}/reaperturas")
    public List<ReaperturaCajaResponse> consultar(@PathVariable Long id) {return service.historial(id);}
}

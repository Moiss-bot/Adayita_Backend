package com.adayita.ventas.controller;

import com.adayita.ventas.dto.PagoResponse;
import com.adayita.ventas.dto.RegistrarPagoRequest;
import com.adayita.ventas.model.MetodoPago;
import com.adayita.ventas.service.PagoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/ventas")
@Tag(name = "Pagos y cobranzas")
@Validated
@PreAuthorize("hasAnyRole('ADMIN', 'CAJERO')")
public class PagoController {

    private final PagoService pagoService;

    public PagoController(
            PagoService pagoService
    ) {
        this.pagoService = pagoService;
    }

    // REGISTRAR PAGO

    @PostMapping("/{ventaId:[0-9]+}/pagos")
    @Operation(summary = "Registrar un pago o cobranza")
    public ResponseEntity<PagoResponse> registrarPago(
            @PathVariable @Positive Long ventaId,
            @Valid @RequestBody RegistrarPagoRequest request,
            Authentication authentication
    ) {

        Long usuarioId =
                obtenerUsuarioId(authentication);

        String usuarioNombre =
                obtenerUsuarioNombre(authentication);

        PagoResponse pago =
                pagoService.registrarPago(
                        ventaId,
                        request,
                        usuarioId,
                        usuarioNombre
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(pago);
    }

    // LISTAR PAGOS DE UNA VENTA

    @GetMapping("/{ventaId:[0-9]+}/pagos")
    @Operation(summary = "Consultar pagos de una venta")
    public List<PagoResponse> listarPorVenta(
            @PathVariable @Positive Long ventaId
    ) {

        return pagoService.listarPorVenta(
                ventaId
        );
    }

    // LISTAR PAGOS POR CLIENTE

    @GetMapping("/pagos/cliente/{clienteId}")
    @Operation(summary = "Consultar pagos de un cliente")
    public List<PagoResponse> listarPorCliente(
            @PathVariable @Positive Long clienteId
    ) {

        return pagoService.listarPorCliente(
                clienteId
        );
    }

    // LISTAR PAGOS POR TRABAJADOR

    @GetMapping("/pagos/usuario/{usuarioId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar cobranzas por trabajador")
    public List<PagoResponse> listarPorUsuario(
            @PathVariable @Positive Long usuarioId
    ) {

        return pagoService.listarPorUsuario(
                usuarioId
        );
    }

    // LISTAR MIS COBRANZAS

    @GetMapping("/pagos/mis-pagos")
    @Operation(summary = "Consultar mis cobranzas")
    public List<PagoResponse> listarMisPagos(
            Authentication authentication
    ) {

        Long usuarioId =
                obtenerUsuarioId(authentication);

        return pagoService.listarPorUsuario(
                usuarioId
        );
    }

    // LISTAR PAGOS POR FECHAS

    @GetMapping("/pagos")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar pagos por fecha y método")
    public List<PagoResponse> listarPorFechas(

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
            MetodoPago metodoPago
    ) {

        return pagoService.listarPorFechas(
                desde,
                hasta,
                metodoPago
        );
    }

    // CONSULTAR TOTAL PAGADO

    @GetMapping("/{ventaId:[0-9]+}/pagos/total")
    @Operation(summary = "Consultar total pagado de una venta")
    public BigDecimal obtenerTotalPagado(
            @PathVariable @Positive Long ventaId
    ) {

        return pagoService.obtenerTotalPagado(
                ventaId
        );
    }

    // CONSULTAR DEUDA PENDIENTE

    @GetMapping("/{ventaId:[0-9]+}/deuda")
    @Operation(summary = "Consultar saldo pendiente de una venta")
    public BigDecimal obtenerDeuda(
            @PathVariable @Positive Long ventaId
    ) {

        return pagoService.obtenerDeuda(
                ventaId
        );
    }

    // CONSULTAR TOTAL POR METODO DE PAGO

    @GetMapping("/pagos/total")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consultar total cobrado por método")
    public BigDecimal obtenerTotalPorMetodo(

            @RequestParam
            MetodoPago metodoPago,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate desde,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate hasta
    ) {

        return pagoService.obtenerTotalPorMetodo(
                metodoPago,
                desde,
                hasta
        );
    }

    // OBTENER ID DEL USUARIO AUTENTICADO

    private Long obtenerUsuarioId(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado"
            );
        }

        if (!(authentication.getDetails()
                instanceof Long usuarioId)
                || usuarioId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Identificador de usuario inválido"
            );
        }

        return usuarioId;
    }

    // OBTENER NOMBRE DEL USUARIO AUTENTICADO

    private String obtenerUsuarioNombre(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado"
            );
        }

        return authentication.getName();
    }
}
package com.adayita.caja.client;

import com.adayita.caja.dto.AbrirJornadaRequest;
import com.adayita.caja.dto.CerrarJornadaRequest;
import com.adayita.caja.dto.HistorialVentasDTO;
import com.adayita.caja.dto.JornadaVentaDTO;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@FeignClient(name = "ms-ventas")
public interface VentaClient {

    // ABRIR JORNADA DE VENTAS

    @PostMapping("/internal/ventas/jornadas/abrir")
    JornadaVentaDTO abrirJornada(

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            @RequestHeader("X-Caja-Internal-Token")
            String internalToken,

            @RequestBody
            AbrirJornadaRequest request
    );

    // CERRAR JORNADA DE VENTAS

    @PostMapping("/internal/ventas/jornadas/{cajaId}/cerrar")
    JornadaVentaDTO cerrarJornada(

            @PathVariable("cajaId")
            Long cajaId,

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            @RequestHeader("X-Caja-Internal-Token")
            String internalToken,

            @RequestBody
            CerrarJornadaRequest request
    );

    // CONSULTAR JORNADA Y TOTALES

    @GetMapping("/internal/ventas/jornadas/{cajaId}")
    JornadaVentaDTO consultarJornada(

            @PathVariable("cajaId")
            Long cajaId,

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            @RequestHeader("X-Caja-Internal-Token")
            String internalToken
    );

    // CONSULTAR HISTORIAL DE VENTAS

    @GetMapping("/api/ventas/historial")
    HistorialVentasDTO consultarHistorial(

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            @RequestParam("desde")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate desde,

            @RequestParam("hasta")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate hasta,

            @RequestParam("pagina")
            int pagina,

            @RequestParam("tamano")
            int tamano
    );

    // CONSULTAR TOTAL POR METODO DE PAGO

    @GetMapping("/api/ventas/pagos/total")
    BigDecimal obtenerTotalPorMetodo(

            @RequestHeader(HttpHeaders.AUTHORIZATION)
            String authorization,

            @RequestParam("metodoPago")
            String metodoPago,

            @RequestParam("desde")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate desde,

            @RequestParam("hasta")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate hasta
    );

    @PostMapping("/internal/ventas/jornadas/{cajaId}/reabrir")
    JornadaVentaDTO reabrirJornada(
            @PathVariable("cajaId") Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestHeader("X-Caja-Internal-Token") String internalToken,
            @RequestBody com.adayita.caja.dto.ReaperturaInternaRequest request
    );
}

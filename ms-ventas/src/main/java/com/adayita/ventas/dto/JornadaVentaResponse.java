package com.adayita.ventas.dto;

import com.adayita.ventas.model.EstadoJornadaVenta;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record JornadaVentaResponse(

        Long cajaId,

        Long inventarioId,

        LocalDate fecha,

        EstadoJornadaVenta estado,

        UUID aperturaOperationKey,

        UUID cierreOperationKey,

        Instant fechaApertura,

        Instant fechaSolicitudCierre,

        Instant fechaCierre,

        Long operacionesPendientes,

        Long cantidadVentas,

        BigDecimal totalVentas,

        BigDecimal totalEfectivo,

        BigDecimal totalYape,

        BigDecimal totalDeuda

) {
}
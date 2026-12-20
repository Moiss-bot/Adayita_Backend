package com.adayita.caja.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record JornadaVentaDTO(

        Long cajaId,

        Long inventarioId,

        LocalDate fecha,

        String estado,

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
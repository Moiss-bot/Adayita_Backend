package com.adayita.caja.dto;

import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.TipoCaja;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CajaResponse(

        Long id,

        LocalDate fecha,

        UUID aperturaOperationKey,

        UUID cierreOperationKey,

        Long inventarioId,

        EstadoCaja estado,

        BigDecimal fondoInicial,

        Integer cuartosIniciales,

        Integer stockMinimo,

        Long usuarioAperturaId,

        String usuarioAperturaNombre,

        OffsetDateTime fechaApertura,

        OffsetDateTime fechaRegistro,

        Long cantidadVentas,

        BigDecimal totalVentas,

        BigDecimal totalEfectivo,

        BigDecimal totalYape,

        BigDecimal totalDeuda,

        BigDecimal totalIngresos,

        BigDecimal totalEgresos,

        BigDecimal efectivoEsperado,

        BigDecimal efectivoContado,

        BigDecimal diferenciaEfectivo,

        BigDecimal yapeVerificado,

        BigDecimal diferenciaYape,

        Long usuarioCierreId,

        String usuarioCierreNombre,

        OffsetDateTime fechaSolicitudCierre,

        OffsetDateTime fechaCierre,

        String observacion,
        TipoCaja tipo

) {
    public CajaResponse(
            Long id,
            LocalDate fecha,
            UUID aperturaOperationKey,
            UUID cierreOperationKey,
            Long inventarioId,
            EstadoCaja estado,
            BigDecimal fondoInicial,
            Integer cuartosIniciales,
            Integer stockMinimo,
            Long usuarioAperturaId,
            String usuarioAperturaNombre,
            OffsetDateTime fechaApertura,
            OffsetDateTime fechaRegistro,
            Long cantidadVentas,
            BigDecimal totalVentas,
            BigDecimal totalEfectivo,
            BigDecimal totalYape,
            BigDecimal totalDeuda,
            BigDecimal totalIngresos,
            BigDecimal totalEgresos,
            BigDecimal efectivoEsperado,
            BigDecimal efectivoContado,
            BigDecimal diferenciaEfectivo,
            BigDecimal yapeVerificado,
            BigDecimal diferenciaYape,
            Long usuarioCierreId,
            String usuarioCierreNombre,
            OffsetDateTime fechaSolicitudCierre,
            OffsetDateTime fechaCierre,
            String observacion
    ) {
        this(
                id,
                fecha,
                aperturaOperationKey,
                cierreOperationKey,
                inventarioId,
                estado,
                fondoInicial,
                cuartosIniciales,
                stockMinimo,
                usuarioAperturaId,
                usuarioAperturaNombre,
                fechaApertura,
                fechaRegistro,
                cantidadVentas,
                totalVentas,
                totalEfectivo,
                totalYape,
                totalDeuda,
                totalIngresos,
                totalEgresos,
                efectivoEsperado,
                efectivoContado,
                diferenciaEfectivo,
                yapeVerificado,
                diferenciaYape,
                usuarioCierreId,
                usuarioCierreNombre,
                fechaSolicitudCierre,
                fechaCierre,
                observacion,
                TipoCaja.VENTAS
        );
    }
}
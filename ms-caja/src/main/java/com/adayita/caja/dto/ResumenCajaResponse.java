package com.adayita.caja.dto;

import com.adayita.caja.model.EstadoCaja;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ResumenCajaResponse(

        Long cajaId,

        LocalDate fecha,

        EstadoCaja estado,

        BigDecimal fondoInicial,

        Long cantidadVentas,

        BigDecimal totalVentas,

        BigDecimal totalEfectivo,

        BigDecimal totalYape,

        BigDecimal totalCobrado,

        BigDecimal totalDeuda,

        BigDecimal totalIngresos,

        BigDecimal totalEgresos,

        BigDecimal efectivoEsperado,

        BigDecimal yapeEsperado

) {}
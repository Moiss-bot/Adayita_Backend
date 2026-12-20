package com.adayita.caja.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record HistorialVentasDTO(

        Long totalVentas,

        BigDecimal totalMonto,

        BigDecimal totalDeuda

) {}
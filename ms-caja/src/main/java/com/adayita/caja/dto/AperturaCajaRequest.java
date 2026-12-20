package com.adayita.caja.dto;

import com.adayita.caja.model.TipoCaja;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record AperturaCajaRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @NotNull(message = "El fondo inicial es obligatorio")
        @DecimalMin(value = "0.00",
                message = "El fondo inicial no puede ser negativo")
        @Digits(integer = 10, fraction = 2,
                message = "El fondo inicial admite hasta dos decimales")
        BigDecimal fondoInicial,

        @NotNull(message = "La cantidad de pollos es obligatoria")
        @Min(value = 0,
                message = "La cantidad de pollos no puede ser negativa")
        @Max(536870911)
        Integer cantidadPollos,

        @NotNull(message = "El stock mínimo es obligatorio")
        @Min(value = 0,
                message = "El stock mínimo no puede ser negativo")
        @Max(536870911)
        Integer stockMinimoPollos,

        TipoCaja tipo

) {
    // Clientes anteriores omiten el tipo: se conserva el flujo de ventas.
    public AperturaCajaRequest {
        if (tipo == null) tipo = TipoCaja.VENTAS;
    }

    public AperturaCajaRequest(UUID operationKey, BigDecimal fondoInicial,
                              Integer cantidadPollos, Integer stockMinimoPollos) {
        this(operationKey, fondoInicial, cantidadPollos, stockMinimoPollos, TipoCaja.VENTAS);
    }
}
package com.adayita.caja.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CierreCajaRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @NotNull(message = "El efectivo contado es obligatorio")
        @DecimalMin(value = "0.00",
                message = "El efectivo contado no puede ser negativo")
        @Digits(integer = 10, fraction = 2,
                message = "El efectivo admite hasta dos decimales")
        BigDecimal efectivoContado,

        @NotNull(message = "El monto verificado en Yape es obligatorio")
        @DecimalMin(value = "0.00",
                message = "El monto de Yape no puede ser negativo")
        @Digits(integer = 10, fraction = 2,
                message = "El monto de Yape admite hasta dos decimales")
        BigDecimal yapeVerificado,

        @Size(max = 250,
                message = "La observación admite hasta 250 caracteres")
        String observacion

) {}
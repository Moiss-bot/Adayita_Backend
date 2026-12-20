package com.adayita.caja.dto;

import com.adayita.caja.model.TipoMovimientoCaja;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record MovimientoCajaRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @NotNull(message = "El tipo de movimiento es obligatorio")
        TipoMovimientoCaja tipo,

        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0.01",
                message = "El monto debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2,
                message = "El monto admite hasta dos decimales")
        BigDecimal monto,

        @NotBlank(message = "El motivo es obligatorio")
        @Size(max = 250,
                message = "El motivo admite hasta 250 caracteres")
        String motivo

) {}
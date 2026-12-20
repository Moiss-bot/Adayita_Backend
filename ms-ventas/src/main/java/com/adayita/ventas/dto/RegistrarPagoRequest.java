package com.adayita.ventas.dto;

import com.adayita.ventas.model.MetodoPago;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record RegistrarPagoRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0.01",
                message = "El monto debe ser mayor que cero")
        @Digits(integer = 12, fraction = 2,
                message = "El monto debe tener como máximo dos decimales")
        BigDecimal monto,

        @NotNull(message = "El método de pago es obligatorio")
        MetodoPago metodoPago,

        @Size(max = 250,
                message = "La observación no debe superar los 250 caracteres")
        String observacion

) {
}
package com.adayita.inventario.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record DescuentoStockRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @NotNull(message = "El ID de venta es obligatorio")
        @Positive(message = "El ID de venta no es válido")
        Long ventaId,

        @NotNull(message = "La cantidad de cuartos es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser mayor a cero")
        Integer cantidadCuartos

) {
}
package com.adayita.ventas.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record DescuentoStockRequest(

        @NotNull
        UUID operationKey,

        @NotNull
        @Positive
        Long ventaId,

        @NotNull
        @Min(1)
        Integer cantidadCuartos

) {
}
package com.adayita.inventario.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record InventarioInicialRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @NotNull(message = "La cantidad de pollos es obligatoria")
        @Min(value = 0, message = "La cantidad de pollos no puede ser negativa")
        Integer cantidadPollos,

        @Min(value = 0, message = "El stock mínimo no puede ser negativo")
        Integer stockMinimoPollos

) {
}
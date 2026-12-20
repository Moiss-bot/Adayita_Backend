package com.adayita.inventario.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ProduccionAdicionalRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @NotNull(message = "La cantidad de pollos es obligatoria")
        @Min(value = 1, message = "Debe agregar al menos un pollo")
        Integer cantidadPollos,

        @Size(max = 250, message = "El motivo no debe superar los 250 caracteres")
        String motivo

) {
}
package com.adayita.inventario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ReposicionStockRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @NotNull(message = "La clave de operación original es obligatoria")
        UUID operacionOrigenKey,

        @NotNull(message = "El ID de venta es obligatorio")
        @Positive(message = "El ID de venta no es válido")
        Long ventaId,

        @NotBlank(message = "Debe indicar el motivo de la reposición")
        @Size(max = 250, message = "El motivo no debe superar los 250 caracteres")
        String motivo

) {
}
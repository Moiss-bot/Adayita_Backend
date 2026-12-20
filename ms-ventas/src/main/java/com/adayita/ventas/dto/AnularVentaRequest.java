package com.adayita.ventas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record AnularVentaRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @NotBlank(message = "El motivo de anulación es obligatorio")
        @Size(max = 250,
                message = "El motivo no debe superar los 250 caracteres")
        String motivo,

        @NotNull(message = "Debe indicar si corresponde reponer el stock")
        Boolean reponerStock

) {
}
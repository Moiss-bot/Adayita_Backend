package com.adayita.ventas.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CerrarJornadaRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey

) {
}
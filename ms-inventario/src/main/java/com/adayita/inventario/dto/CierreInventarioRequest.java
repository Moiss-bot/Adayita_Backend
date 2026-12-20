package com.adayita.inventario.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CierreInventarioRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey

) {
}
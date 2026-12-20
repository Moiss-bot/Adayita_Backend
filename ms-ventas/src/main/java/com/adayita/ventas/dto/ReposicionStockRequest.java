package com.adayita.ventas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ReposicionStockRequest(

        @NotNull
        UUID operationKey,

        @NotNull
        UUID operacionOrigenKey,

        @NotNull
        @Positive
        Long ventaId,

        @NotBlank
        @Size(max = 250)
        String motivo

) {
}
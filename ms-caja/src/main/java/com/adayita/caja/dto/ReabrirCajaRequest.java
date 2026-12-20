package com.adayita.caja.dto;
import jakarta.validation.constraints.*;
import java.util.UUID;

public record ReabrirCajaRequest(
        @NotNull UUID operationKey,
        @NotNull UUID cierreOperationKey,
        @NotBlank @Size(max=250) String motivo,
        @AssertTrue boolean efectivoEnCaja
) {}

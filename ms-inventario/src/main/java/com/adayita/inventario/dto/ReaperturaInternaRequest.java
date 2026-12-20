package com.adayita.inventario.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ReaperturaInternaRequest(
        @NotNull UUID operationKey,
        @NotNull UUID cierreOperationKey
) {}

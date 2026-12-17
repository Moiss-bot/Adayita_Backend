package com.adayita.producto.dto;

import com.adayita.producto.model.TipoAfectacionIgv;
import jakarta.validation.constraints.NotNull;

public record AfectacionIgvRequest(
        @NotNull(message = "La clasificacion tributaria es obligatoria")
        TipoAfectacionIgv afectacionIgv
) {}

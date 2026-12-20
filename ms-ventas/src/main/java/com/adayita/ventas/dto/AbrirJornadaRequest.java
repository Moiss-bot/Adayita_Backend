package com.adayita.ventas.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.util.UUID;

public record AbrirJornadaRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @NotNull(message = "El identificador de caja es obligatorio")
        @Positive(message = "El identificador de caja debe ser positivo")
        Long cajaId,

        // Nulo identifica una sesión exclusiva de cobranza, sin inventario.
        @Positive(message = "El identificador de inventario debe ser positivo")
        Long inventarioId,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate fecha

) {
}
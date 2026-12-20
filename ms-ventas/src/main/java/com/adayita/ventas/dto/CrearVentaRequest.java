package com.adayita.ventas.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.UUID;

public record CrearVentaRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @Positive(message = "El ID del cliente debe ser positivo")
        Long clienteId,

        @NotEmpty(message = "La venta debe contener al menos un producto")
        List<@NotNull @Valid DetalleVentaRequest> detalles,

        List<@NotNull @Valid RegistrarPagoRequest> pagos

) {
}
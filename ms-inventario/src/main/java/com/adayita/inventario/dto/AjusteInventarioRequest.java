package com.adayita.inventario.dto;

import com.adayita.inventario.model.TipoMovimiento;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record AjusteInventarioRequest(

        @NotNull(message = "La clave de operación es obligatoria")
        UUID operationKey,

        @NotNull(message = "El tipo de ajuste es obligatorio")
        TipoMovimiento tipo,

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser mayor a cero")
        Integer cantidadCuartos,

        @NotBlank(message = "Debe indicar el motivo del ajuste")
        @Size(max = 250, message = "El motivo no debe superar los 250 caracteres")
        String motivo

) {
}
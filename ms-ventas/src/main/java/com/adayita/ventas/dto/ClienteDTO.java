package com.adayita.ventas.dto;

import java.time.Instant;

public record ClienteDTO(

        Long id,
        String nombre,
        String apellido,
        String telefono,
        Boolean activo,
        Instant fechaRegistro

) {

    public String nombreCompleto() {
        return ((nombre == null ? "" : nombre) + " "
                + (apellido == null ? "" : apellido)).strip();
    }
}
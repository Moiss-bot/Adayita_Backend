package com.adayita.cliente.dto;

import java.time.Instant;

public record ClienteResponse(

        Long id,
        String nombre,
        String apellido,
        String telefono,
        Boolean activo,
        Instant fechaRegistro

) {
}
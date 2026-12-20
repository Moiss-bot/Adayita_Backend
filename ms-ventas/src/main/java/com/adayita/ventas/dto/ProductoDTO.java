package com.adayita.ventas.dto;

import java.math.BigDecimal;

public record ProductoDTO(

        Long id,
        String nombre,
        String descripcion,
        BigDecimal precio,
        Integer cuartosPollo,
        Boolean activo

) {
}
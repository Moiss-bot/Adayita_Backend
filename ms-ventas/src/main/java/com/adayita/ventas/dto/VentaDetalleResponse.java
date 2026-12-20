package com.adayita.ventas.dto;

import java.math.BigDecimal;

public record VentaDetalleResponse(

        Long id,
        Long productoId,
        String productoNombre,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal,
        Integer cuartosPollo,
        Integer totalCuartos

) {
}
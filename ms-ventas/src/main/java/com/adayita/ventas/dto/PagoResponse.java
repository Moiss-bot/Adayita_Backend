package com.adayita.ventas.dto;

import com.adayita.ventas.model.MetodoPago;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PagoResponse(

        Long id,
        UUID operationKey,
        Long ventaId,
        BigDecimal monto,
        MetodoPago metodoPago,
        Long usuarioId,
        String usuarioNombre,
        OffsetDateTime fechaPago,
        String observacion

) {
}
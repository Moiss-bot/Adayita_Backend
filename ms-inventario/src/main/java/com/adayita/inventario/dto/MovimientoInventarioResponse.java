package com.adayita.inventario.dto;

import com.adayita.inventario.model.TipoMovimiento;

import java.time.Instant;
import java.util.UUID;

public record MovimientoInventarioResponse(

        Long id,

        Long inventarioId,

        UUID operationKey,
        UUID operacionOrigenKey,

        Long ventaId,

        TipoMovimiento tipo,

        Integer cantidadCuartos,
        Integer stockAnterior,
        Integer stockNuevo,

        String motivo,

        Long usuarioId,

        Instant fechaHora

) {
}
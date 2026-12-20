package com.adayita.caja.dto;

import java.time.Instant;
import java.util.UUID;

public record InventarioOperacionDTO(

        Long id,

        Long inventarioId,

        UUID operationKey,

        UUID operacionOrigenKey,

        Long ventaId,

        String tipo,

        Integer cantidadCuartos,

        Integer stockAnterior,

        Integer stockNuevo,

        String motivo,

        Long usuarioId,

        Instant fechaHora

) {}
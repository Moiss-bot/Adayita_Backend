package com.adayita.caja.dto;

import com.adayita.caja.model.TipoMovimientoCaja;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record MovimientoCajaResponse(

        Long id,

        Long cajaId,

        UUID operationKey,

        TipoMovimientoCaja tipo,

        BigDecimal monto,

        String motivo,

        Long usuarioId,

        String usuarioNombre,

        OffsetDateTime fechaHora

) {}
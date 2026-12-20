package com.adayita.caja.dto;

import java.time.LocalDate;
import java.util.UUID;

public record AbrirJornadaRequest(

        UUID operationKey,

        Long cajaId,

        Long inventarioId,

        LocalDate fecha

) {
}
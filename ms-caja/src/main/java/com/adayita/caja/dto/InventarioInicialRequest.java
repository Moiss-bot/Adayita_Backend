package com.adayita.caja.dto;

import java.util.UUID;

public record InventarioInicialRequest(

        UUID operationKey,

        Integer cantidadPollos,

        Integer stockMinimoPollos

) {}
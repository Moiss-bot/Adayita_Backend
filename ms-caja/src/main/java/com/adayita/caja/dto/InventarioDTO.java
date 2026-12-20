package com.adayita.caja.dto;

import java.time.Instant;
import java.time.LocalDate;

public record InventarioDTO(

        Long id,

        LocalDate fecha,

        Integer cuartosIniciales,

        Integer cuartosDisponibles,

        Integer pollosEnterosDisponibles,

        Integer cuartosRestantes,

        Integer stockMinimo,

        Boolean stockBajo,

        Boolean stockAgotado,

        String estado,

        Long usuarioAperturaId,

        Long usuarioCierreId,

        Instant fechaApertura,

        Instant fechaCierre

) {}
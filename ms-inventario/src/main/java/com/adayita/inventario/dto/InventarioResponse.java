package com.adayita.inventario.dto;

import com.adayita.inventario.model.EstadoInventario;

import java.time.Instant;
import java.time.LocalDate;

public record InventarioResponse(

        Long id,
        LocalDate fecha,

        Integer cuartosIniciales,
        Integer cuartosDisponibles,

        Integer pollosEnterosDisponibles,
        Integer cuartosRestantes,

        Integer stockMinimo,

        Boolean stockBajo,
        Boolean stockAgotado,

        EstadoInventario estado,

        Long usuarioAperturaId,
        Long usuarioCierreId,

        Instant fechaApertura,
        Instant fechaCierre

) {
}
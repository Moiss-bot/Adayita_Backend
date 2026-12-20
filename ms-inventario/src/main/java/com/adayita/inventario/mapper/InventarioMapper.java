package com.adayita.inventario.mapper;

import com.adayita.inventario.dto.InventarioResponse;
import com.adayita.inventario.model.Inventario;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface InventarioMapper {

    @Mapping(
            target = "pollosEnterosDisponibles",
            expression = "java(inventario.getCuartosDisponibles() / 4)"
    )
    @Mapping(
            target = "cuartosRestantes",
            expression = "java(inventario.getCuartosDisponibles() % 4)"
    )
    @Mapping(
            target = "stockBajo",
            expression = "java(inventario.getCuartosDisponibles() <= inventario.getStockMinimo())"
    )
    @Mapping(
            target = "stockAgotado",
            expression = "java(inventario.getCuartosDisponibles() == 0)"
    )
    InventarioResponse toResponse(Inventario inventario);

    List<InventarioResponse> toResponseList(
            List<Inventario> inventarios
    );
}
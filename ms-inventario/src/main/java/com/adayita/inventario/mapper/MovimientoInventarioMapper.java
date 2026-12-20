package com.adayita.inventario.mapper;

import com.adayita.inventario.dto.MovimientoInventarioResponse;
import com.adayita.inventario.model.MovimientoInventario;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface MovimientoInventarioMapper {

    @Mapping(
            target = "inventarioId",
            source = "inventario.id"
    )
    MovimientoInventarioResponse toResponse(
            MovimientoInventario movimiento
    );

    List<MovimientoInventarioResponse> toResponseList(
            List<MovimientoInventario> movimientos
    );
}
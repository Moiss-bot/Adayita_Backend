package com.adayita.ventas.mapper;

import com.adayita.ventas.dto.VentaDetalleResponse;
import com.adayita.ventas.model.VentaDetalle;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface VentaDetalleMapper {

    VentaDetalleResponse toResponse(VentaDetalle detalle);

    List<VentaDetalleResponse> toResponseList(
            List<VentaDetalle> detalles
    );
}
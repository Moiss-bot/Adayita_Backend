package com.adayita.ventas.mapper;

import com.adayita.ventas.dto.PagoResponse;
import com.adayita.ventas.model.Pago;
import com.adayita.ventas.model.PeruTime;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface PagoMapper {

    @Mapping(target = "ventaId", source = "venta.id")
    @Mapping(
            target = "fechaPago",
            source = "fechaPago",
            qualifiedByName = "fechaPeru"
    )
    PagoResponse toResponse(Pago pago);

    List<PagoResponse> toResponseList(List<Pago> pagos);

    @Named("fechaPeru")
    default OffsetDateTime convertirFecha(Instant fecha) {
        return PeruTime.convertir(fecha);
    }
}
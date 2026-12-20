package com.adayita.caja.mapper;

import com.adayita.caja.dto.MovimientoCajaResponse;
import com.adayita.caja.model.MovimientoCaja;
import com.adayita.caja.model.PeruTime;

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
public interface MovimientoCajaMapper {

    @Mapping(
            target = "cajaId",
            source = "caja.id"
    )

    @Mapping(
            target = "fechaHora",
            source = "fechaHora",
            qualifiedByName = "convertirFechaMovimientoCaja"
    )
    MovimientoCajaResponse toResponse(
            MovimientoCaja movimiento
    );

    List<MovimientoCajaResponse> toResponseList(
            List<MovimientoCaja> movimientos
    );

    @Named("convertirFechaMovimientoCaja")
    default OffsetDateTime convertirFecha(Instant fecha) {

        if (fecha == null) {
            return null;
        }

        return PeruTime.convertir(fecha);
    }
}
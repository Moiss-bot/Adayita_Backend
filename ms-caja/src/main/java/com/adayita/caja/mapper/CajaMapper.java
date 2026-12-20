package com.adayita.caja.mapper;

import com.adayita.caja.dto.CajaResponse;
import com.adayita.caja.model.Caja;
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
public interface CajaMapper {

    @Mapping(
            target = "fechaApertura",
            source = "fechaApertura",
            qualifiedByName = "convertirFechaCaja"
    )

    @Mapping(
            target = "fechaRegistro",
            source = "fechaRegistro",
            qualifiedByName = "convertirFechaCaja"
    )

    @Mapping(
            target = "fechaSolicitudCierre",
            source = "fechaSolicitudCierre",
            qualifiedByName = "convertirFechaCaja"
    )

    @Mapping(
            target = "fechaCierre",
            source = "fechaCierre",
            qualifiedByName = "convertirFechaCaja"
    )
    CajaResponse toResponse(Caja caja);

    List<CajaResponse> toResponseList(List<Caja> cajas);

    @Named("convertirFechaCaja")
    default OffsetDateTime convertirFecha(Instant fecha) {

        if (fecha == null) {
            return null;
        }

        return PeruTime.convertir(fecha);
    }
}
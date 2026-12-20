package com.adayita.ventas.mapper;

import com.adayita.ventas.dto.VentaResponse;
import com.adayita.ventas.model.EstadoPago;
import com.adayita.ventas.model.Pago;
import com.adayita.ventas.model.PeruTime;
import com.adayita.ventas.model.Venta;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;

@Mapper(
        componentModel = "spring",
        uses = {
                VentaDetalleMapper.class,
                PagoMapper.class
        },
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface VentaMapper {

    @Mapping(target = "id", source = "venta.id")

    @Mapping(
            target = "codigoVenta",
            source = "venta.id",
            qualifiedByName = "codigoVenta"
    )

    @Mapping(
            target = "fecha",
            source = "venta.fecha",
            qualifiedByName = "convertirFechaVenta"
    )

    @Mapping(
            target = "fechaConfirmacion",
            source = "venta.fechaConfirmacion",
            qualifiedByName = "convertirFechaVenta"
    )

    @Mapping(
            target = "fechaAnulacion",
            source = "venta.fechaAnulacion",
            qualifiedByName = "convertirFechaVenta"
    )

    @Mapping(target = "detalles", source = "venta.detalles")
    @Mapping(target = "pagos", source = "pagos")
    @Mapping(target = "totalPagado", source = "totalPagado")
    @Mapping(target = "totalEfectivo", source = "totalEfectivo")
    @Mapping(target = "totalYape", source = "totalYape")
    @Mapping(target = "deuda", source = "deuda")
    @Mapping(target = "estadoPago", source = "estadoPago")
    VentaResponse toResponse(
            Venta venta,
            List<Pago> pagos,
            BigDecimal totalPagado,
            BigDecimal totalEfectivo,
            BigDecimal totalYape,
            BigDecimal deuda,
            EstadoPago estadoPago
    );

    @Named("convertirFechaVenta")
    default OffsetDateTime convertirFecha(Instant fecha) {

        if (fecha == null) {
            return null;
        }

        return PeruTime.convertir(fecha);
    }

    @Named("codigoVenta")
    default String generarCodigoVenta(Long id) {

        if (id == null) {
            return null;
        }

        return String.format(Locale.ROOT, "V-%06d", id);
    }
}
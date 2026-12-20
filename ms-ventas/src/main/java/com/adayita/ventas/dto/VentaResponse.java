package com.adayita.ventas.dto;

import com.adayita.ventas.model.EstadoPago;
import com.adayita.ventas.model.EstadoVenta;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record VentaResponse(

        Long id,
        String codigoVenta,
        UUID operationKey,

        Long clienteId,
        String clienteNombre,

        Long usuarioId,
        String usuarioNombre,

        Long inventarioId,

        OffsetDateTime fecha,
        OffsetDateTime fechaConfirmacion,

        BigDecimal total,
        Integer totalCuartos,

        BigDecimal totalPagado,
        BigDecimal totalEfectivo,
        BigDecimal totalYape,
        BigDecimal deuda,

        EstadoVenta estado,
        EstadoPago estadoPago,

        List<VentaDetalleResponse> detalles,
        List<PagoResponse> pagos,

        OffsetDateTime fechaAnulacion,
        Long usuarioAnulacionId,
        String usuarioAnulacionNombre,
        String motivoAnulacion

) {
}
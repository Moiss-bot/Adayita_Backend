package com.adayita.ventas.dto;

import java.math.BigDecimal;
import java.util.List;

public record HistorialVentas(

        List<VentaResponse> contenido,

        int pagina,
        int tamano,
        long totalElementos,
        int totalPaginas,

        long totalVentas,

        BigDecimal totalMonto,
        BigDecimal totalPagado,
        BigDecimal totalEfectivo,
        BigDecimal totalYape,
        BigDecimal totalDeuda

) {
}
package com.adayita.ventas.service;

import com.adayita.ventas.model.VentaOperacion;

public record ResultadoReservaVenta(
        VentaOperacion operacion,
        boolean nueva
) {
}
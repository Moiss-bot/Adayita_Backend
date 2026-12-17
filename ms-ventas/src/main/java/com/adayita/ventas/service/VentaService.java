package com.adayita.ventas.service;

import com.adayita.ventas.dto.CrearVentaRequest;
import com.adayita.ventas.model.Venta;

import java.util.List;

public interface VentaService {
    List<Venta> listarVentas();
    Venta obtenerVenta(Long id);
    Venta crearVenta(CrearVentaRequest request);
    boolean tieneVentas(Long productoId);
    Venta anularVenta(Long id);
    void eliminarVenta(Long id);
}

package com.adayita.producto.service;

import com.adayita.producto.model.Producto;
import com.adayita.producto.dto.AjusteStockRequest;
import com.adayita.producto.model.AjusteInventario;
import com.adayita.producto.model.TipoAfectacionIgv;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ProductoService {

    List<Producto> listar(String consulta);

    List<Producto> listarStockBajo();

    Producto obtenerProducto(Long id);

    Producto crearProducto(Producto producto);

    Producto actualizarProducto(Long id, Producto cambios);

    Producto actualizarAfectacionIgv(Long id, TipoAfectacionIgv afectacionIgv);

    Producto descontarStock(Long id, int cantidad);

    Producto reponerStock(Long id, int cantidad);

    Producto ajustarStock(Long id, AjusteStockRequest ajuste);

    List<AjusteInventario> historialAjustes(Long id);

    void aplicarStockVenta(UUID idOperacion, Map<Long, Integer> cantidades, boolean reversa);

    void eliminarProducto(Long id);
}
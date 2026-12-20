package com.adayita.producto.service;

import com.adayita.producto.dto.ProductoRequest;
import com.adayita.producto.dto.ProductoResponse;

import java.util.List;

public interface ProductoService {

    List<ProductoResponse> listar(String consulta);

    List<ProductoResponse> listarInactivos();

    ProductoResponse obtenerProducto(Long id);

    ProductoResponse crearProducto(ProductoRequest request);

    ProductoResponse actualizarProducto(Long id, ProductoRequest request);

    void eliminarProducto(Long id);

    ProductoResponse reactivarProducto(Long id);
}
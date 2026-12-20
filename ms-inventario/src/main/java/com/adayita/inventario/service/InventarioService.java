package com.adayita.inventario.service;

import com.adayita.inventario.dto.*;

import java.time.LocalDate;
import java.util.List;

public interface InventarioService {

    InventarioResponse obtenerActual();

    InventarioResponse obtenerPorId(Long id);

    InventarioResponse obtenerPorFecha(LocalDate fecha);

    List<InventarioResponse> listar(
            LocalDate desde,
            LocalDate hasta
    );

    MovimientoInventarioResponse registrarInicial(
            InventarioInicialRequest request,
            Long usuarioId
    );

    MovimientoInventarioResponse agregarProduccion(
            Long inventarioId,
            ProduccionAdicionalRequest request,
            Long usuarioId
    );

    MovimientoInventarioResponse ajustarInventario(
            Long inventarioId,
            AjusteInventarioRequest request,
            Long usuarioId
    );

    MovimientoInventarioResponse descontarStock(
            Long inventarioId,
            DescuentoStockRequest request,
            Long usuarioId
    );

    MovimientoInventarioResponse reponerStock(
            Long inventarioId,
            ReposicionStockRequest request,
            Long usuarioId
    );

    MovimientoInventarioResponse cerrarInventario(
            Long inventarioId,
            CierreInventarioRequest request,
            Long usuarioId
    );

    List<MovimientoInventarioResponse> listarMovimientos(
            Long inventarioId
    );

    List<MovimientoInventarioResponse> listarMovimientosPorUsuario(
            Long usuarioId
    );

    List<MovimientoInventarioResponse> listarMovimientosPorVenta(
            Long ventaId
    );
}
package com.adayita.ventas.service;

import com.adayita.ventas.dto.CrearVentaRequest;
import com.adayita.ventas.dto.AnularVentaRequest;
import com.adayita.ventas.dto.VentaResponse;

import java.util.List;
import java.util.UUID;

public interface VentaService {

    // REGISTRAR VENTA

    VentaResponse crearVenta(
            CrearVentaRequest request,
            Long usuarioId,
            String usuarioNombre,
            String authorization
    );

    // OBTENER VENTA POR ID

    VentaResponse obtenerVenta(
            Long ventaId
    );

    // LISTAR VENTAS

    List<VentaResponse> listarVentas();

    // LISTAR VENTAS POR CLIENTE

    List<VentaResponse> listarPorCliente(
            Long clienteId
    );

    // LISTAR VENTAS POR TRABAJADOR

    List<VentaResponse> listarPorUsuario(
            Long usuarioId
    );

    // LISTAR VENTAS CON DEUDA

    List<VentaResponse> listarPendientes();

    // LISTAR DEUDAS POR CLIENTE

    List<VentaResponse> listarPendientesPorCliente(
            Long clienteId
    );

    // CONSULTAR VENTA POR CLAVE DE OPERACION

    VentaResponse obtenerPorOperationKey(
            UUID operationKey,
            Long usuarioId
    );

    // ANULAR VENTA

    VentaResponse anularVenta(
            Long ventaId,
            AnularVentaRequest request,
            Long usuarioId,
            String usuarioNombre,
            String authorization
    );
}
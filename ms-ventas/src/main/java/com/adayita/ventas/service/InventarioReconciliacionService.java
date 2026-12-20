package com.adayita.ventas.service;

import com.adayita.ventas.client.InventarioClient;

import com.adayita.ventas.dto.DescuentoStockRequest;
import com.adayita.ventas.dto.InventarioOperacionDTO;
import com.adayita.ventas.dto.ReposicionStockRequest;

import com.adayita.ventas.model.Venta;
import com.adayita.ventas.model.VentaOperacion;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.UUID;

@Service
public class InventarioReconciliacionService {

    private final InventarioClient inventarioClient;
    private final InventarioVerificacionService verificacion;
    private final String internalToken;

    public InventarioReconciliacionService(
            InventarioClient inventarioClient,
            InventarioVerificacionService verificacion,
            @Value("${inventario.internal.token}")
            String internalToken
    ) {
        this.inventarioClient = inventarioClient;
        this.verificacion = verificacion;
        this.internalToken = internalToken;
    }

    // DESCONTAR O RECUPERAR DESCUENTO

    public boolean reconciliarDescuento(
            Venta venta,
            VentaOperacion operacion,
            String authorization
    ) {

        validarDatos(venta, operacion, authorization);

        // Una venta de papas no consume stock de pollo.
        if (venta.getTotalCuartos() == 0) {
            return true;
        }

        DescuentoStockRequest request =
                new DescuentoStockRequest(
                        operacion.getInventarioOperationKey(),
                        venta.getId(),
                        venta.getTotalCuartos()
                );

        InventarioOperacionDTO resultado =
                inventarioClient.descontarStock(
                        venta.getInventarioId(),
                        authorization,
                        internalToken,
                        request
                );

        return verificacion.descuentoConfirmado(
                venta.getInventarioId(),
                venta.getUsuarioId(),
                request,
                resultado
        );
    }

    // REPONER O RECUPERAR REPOSICION

    public boolean reconciliarReposicion(
            Venta venta,
            VentaOperacion operacion,
            UUID reposicionOperationKey,
            Long usuarioId,
            String motivo,
            String authorization
    ) {

        validarDatos(venta, operacion, authorization);

        if (reposicionOperationKey == null
                || usuarioId == null
                || usuarioId <= 0
                || motivo == null
                || motivo.isBlank()
                || motivo.strip().length() > 250) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Datos de reposición inválidos"
            );
        }

        if (venta.getTotalCuartos() == 0) {
            return true;
        }

        if (!operacion.isInventarioConfirmado()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El descuento original no está confirmado"
            );
        }

        if (reposicionOperationKey.equals(
                operacion.getInventarioOperationKey()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La reposición requiere una clave independiente"
            );
        }

        ReposicionStockRequest request =
                new ReposicionStockRequest(
                        reposicionOperationKey,
                        operacion.getInventarioOperationKey(),
                        venta.getId(),
                        motivo.strip()
                );

        InventarioOperacionDTO resultado =
                inventarioClient.reponerStock(
                        venta.getInventarioId(),
                        authorization,
                        internalToken,
                        request
                );

        return verificacion.reposicionConfirmada(
                venta.getInventarioId(),
                usuarioId,
                venta.getTotalCuartos(),
                request,
                resultado
        );
    }

    // VALIDAR DATOS DE LA OPERACION

    private void validarDatos(
            Venta venta,
            VentaOperacion operacion,
            String authorization
    ) {

        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Token de acceso requerido"
            );
        }

        if (internalToken == null
                || internalToken.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Servicio de inventario no configurado"
            );
        }

        if (venta == null
                || operacion == null
                || venta.getId() == null
                || venta.getId() <= 0
                || venta.getInventarioId() == null
                || venta.getInventarioId() <= 0
                || venta.getUsuarioId() == null
                || venta.getOperationKey() == null
                || venta.getTotalCuartos() == null
                || venta.getTotalCuartos() < 0
                || operacion.getInventarioOperationKey() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Datos de operación de inventario inválidos"
            );
        }

        if (!Objects.equals(
                venta.getId(),
                operacion.getVentaId()
        )
                || !Objects.equals(
                venta.getOperationKey(),
                operacion.getOperationKey()
        )
                || !Objects.equals(
                venta.getUsuarioId(),
                operacion.getUsuarioId()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La venta no corresponde a la operación"
            );
        }
    }
}
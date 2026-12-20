package com.adayita.caja.service;

import com.adayita.caja.dto.InventarioDTO;
import com.adayita.caja.dto.InventarioOperacionDTO;
import com.adayita.caja.model.Caja;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@Service
public class InventarioVerificacionService {

    public void validarApertura(
            Caja caja,
            InventarioOperacionDTO movimiento,
            InventarioDTO inventario
    ) {

        validarMovimiento(movimiento);

        boolean valido = inventario != null

                && "INICIAL".equals(movimiento.tipo())

                && Objects.equals(
                caja.getAperturaOperationKey(),
                movimiento.operationKey()
        )

                && Objects.equals(
                caja.getUsuarioAperturaId(),
                movimiento.usuarioId()
        )

                && Objects.equals(
                caja.getCuartosIniciales(),
                movimiento.cantidadCuartos()
        )

                && Objects.equals(
                movimiento.stockAnterior(),
                0
        )

                && Objects.equals(
                caja.getCuartosIniciales(),
                movimiento.stockNuevo()
        )

                && Objects.equals(
                inventario.id(),
                movimiento.inventarioId()
        )

                && Objects.equals(
                caja.getFecha(),
                inventario.fecha()
        )

                && Objects.equals(
                caja.getCuartosIniciales(),
                inventario.cuartosIniciales()
        )

                && Objects.equals(
                caja.getStockMinimo(),
                inventario.stockMinimo()
        )

                && Objects.equals(
                caja.getUsuarioAperturaId(),
                inventario.usuarioAperturaId()
        )

                && "ABIERTO".equals(inventario.estado())

                && inventario.fechaApertura() != null;

        if (!valido) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo verificar la apertura del inventario"
            );
        }
    }

    public void validarCierre(
            Caja caja,
            InventarioOperacionDTO movimiento,
            InventarioDTO inventario
    ) {

        validarMovimiento(movimiento);

        boolean valido = inventario != null

                && "CIERRE".equals(movimiento.tipo())

                && Objects.equals(
                caja.getCierreOperationKey(),
                movimiento.operationKey()
        )

                && Objects.equals(
                caja.getInventarioId(),
                movimiento.inventarioId()
        )

                && Objects.equals(
                caja.getUsuarioCierreId(),
                movimiento.usuarioId()
        )

                && Objects.equals(
                movimiento.cantidadCuartos(),
                0
        )

                && Objects.equals(
                movimiento.stockAnterior(),
                movimiento.stockNuevo()
        )

                && Objects.equals(
                caja.getInventarioId(),
                inventario.id()
        )

                && Objects.equals(
                caja.getFecha(),
                inventario.fecha()
        )

                && Objects.equals(
                movimiento.stockNuevo(),
                inventario.cuartosDisponibles()
        )

                && Objects.equals(
                caja.getUsuarioCierreId(),
                inventario.usuarioCierreId()
        )

                && "CERRADO".equals(inventario.estado())

                && inventario.fechaCierre() != null;

        if (!valido) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo verificar el cierre del inventario"
            );
        }
    }

    private void validarMovimiento(
            InventarioOperacionDTO movimiento
    ) {

        if (movimiento == null

                || movimiento.id() == null
                || movimiento.id() <= 0

                || movimiento.inventarioId() == null
                || movimiento.inventarioId() <= 0

                || movimiento.operationKey() == null

                || movimiento.usuarioId() == null
                || movimiento.usuarioId() <= 0

                || movimiento.cantidadCuartos() == null
                || movimiento.cantidadCuartos() < 0

                || movimiento.stockAnterior() == null
                || movimiento.stockAnterior() < 0

                || movimiento.stockNuevo() == null
                || movimiento.stockNuevo() < 0

                || movimiento.fechaHora() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Respuesta de inventario inválida"
            );
        }
    }
}
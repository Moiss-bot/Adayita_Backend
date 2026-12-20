package com.adayita.ventas.service;

import com.adayita.ventas.dto.DescuentoStockRequest;
import com.adayita.ventas.dto.ReposicionStockRequest;
import com.adayita.ventas.dto.InventarioOperacionDTO;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@Service
public class InventarioVerificacionService {

    // VERIFICAR DESCUENTO DE INVENTARIO

    public boolean descuentoConfirmado(
            Long inventarioId,
            Long usuarioId,
            DescuentoStockRequest request,
            InventarioOperacionDTO operacion
    ) {

        validarOperacion(operacion);

        boolean coincide =
                Objects.equals(
                        inventarioId,
                        operacion.inventarioId()
                )
                        && Objects.equals(
                        request.operationKey(),
                        operacion.operationKey()
                )
                        && Objects.equals(
                        request.ventaId(),
                        operacion.ventaId()
                )
                        && Objects.equals(
                        usuarioId,
                        operacion.usuarioId()
                )
                        && Objects.equals(
                        request.cantidadCuartos(),
                        operacion.cantidadCuartos()
                )
                        && "DESCUENTO_VENTA".equals(
                        operacion.tipo()
                )
                        && operacion.operacionOrigenKey() == null;

        if (!coincide) {

            throw respuestaInconsistente(
                    "El descuento no corresponde a la venta solicitada"
            );
        }

        long stockEsperado =
                (long) operacion.stockAnterior()
                        - request.cantidadCuartos();

        if (stockEsperado != operacion.stockNuevo()
                || stockEsperado < 0) {

            throw respuestaInconsistente(
                    "El descuento presenta una inconsistencia de stock"
            );
        }

        return true;
    }

    // VERIFICAR REPOSICION DE INVENTARIO

    public boolean reposicionConfirmada(
            Long inventarioId,
            Long usuarioId,
            Integer cantidadCuartos,
            ReposicionStockRequest request,
            InventarioOperacionDTO operacion
    ) {

        validarOperacion(operacion);

        if (cantidadCuartos == null
                || cantidadCuartos <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cantidad de reposición inválida"
            );
        }

        boolean coincide =
                Objects.equals(
                        inventarioId,
                        operacion.inventarioId()
                )
                        && Objects.equals(
                        request.operationKey(),
                        operacion.operationKey()
                )
                        && Objects.equals(
                        request.operacionOrigenKey(),
                        operacion.operacionOrigenKey()
                )
                        && Objects.equals(
                        request.ventaId(),
                        operacion.ventaId()
                )
                        && Objects.equals(
                        usuarioId,
                        operacion.usuarioId()
                )
                        && Objects.equals(
                        cantidadCuartos,
                        operacion.cantidadCuartos()
                )
                        && "REPOSICION_ANULACION".equals(
                        operacion.tipo()
                );

        if (!coincide) {

            throw respuestaInconsistente(
                    "La reposición no corresponde al descuento original"
            );
        }

        long stockEsperado =
                (long) operacion.stockAnterior()
                        + cantidadCuartos;

        if (stockEsperado != operacion.stockNuevo()) {

            throw respuestaInconsistente(
                    "La reposición presenta una inconsistencia de stock"
            );
        }

        return true;
    }

    // VALIDAR RESPUESTA DEL MICROSERVICIO

    private void validarOperacion(
            InventarioOperacionDTO operacion
    ) {

        if (operacion == null
                || operacion.id() == null
                || operacion.id() <= 0
                || operacion.inventarioId() == null
                || operacion.operationKey() == null
                || operacion.ventaId() == null
                || operacion.usuarioId() == null
                || operacion.tipo() == null
                || operacion.cantidadCuartos() == null
                || operacion.cantidadCuartos() <= 0
                || operacion.stockAnterior() == null
                || operacion.stockNuevo() == null
                || operacion.stockAnterior() < 0
                || operacion.stockNuevo() < 0
                || operacion.fechaHora() == null) {

            throw respuestaInconsistente(
                    "Respuesta inválida del servicio de inventario"
            );
        }
    }

    // MANEJAR RESPUESTAS INCONSISTENTES

    private ResponseStatusException respuestaInconsistente(
            String mensaje
    ) {

        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                mensaje
        );
    }
}
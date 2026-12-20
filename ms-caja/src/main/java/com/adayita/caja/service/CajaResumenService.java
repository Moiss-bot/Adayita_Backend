package com.adayita.caja.service;

import com.adayita.caja.client.VentaClient;
import com.adayita.caja.dto.JornadaVentaDTO;
import com.adayita.caja.dto.ResumenCajaResponse;

import com.adayita.caja.model.Caja;
import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.MovimientoCaja;
import com.adayita.caja.model.TipoMovimientoCaja;

import com.adayita.caja.repository.MovimientoCajaRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
public class CajaResumenService {

    private final VentaClient ventaClient;

    private final MovimientoCajaRepository movimientoRepository;

    private final CajaPersistenciaService persistencia;

    private final String internalToken;

    public CajaResumenService(
            VentaClient ventaClient,
            MovimientoCajaRepository movimientoRepository,
            CajaPersistenciaService persistencia,

            @Value("${caja.internal.token:}")
            String internalToken
    ) {

        this.ventaClient = ventaClient;
        this.movimientoRepository = movimientoRepository;
        this.persistencia = persistencia;
        this.internalToken = internalToken;
    }

    // CONSULTAR RESUMEN DE CAJA

    public ResumenCajaResponse consultarResumen(
            Long cajaId,
            String authorization
    ) {

        Caja caja = persistencia.obtenerPorId(cajaId);

        if (caja.getEstado() == EstadoCaja.CERRADA) {

            return resumenHistorico(caja);
        }

        boolean disponible =
                caja.getEstado() == EstadoCaja.ABIERTA
                        || caja.getEstado()
                        == EstadoCaja.CIERRE_EN_PROCESO
                        || (
                        caja.getEstado()
                                == EstadoCaja.REQUIERE_REVISION
                                && caja.getFechaApertura() != null
                                && caja.getCierreOperationKey() != null
                );

        if (!disponible) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La caja no se encuentra disponible para consultar"
            );
        }

        validarAuthorization(authorization);

        validarTokenInterno();

        return resumenActual(
                caja,
                authorization
        );
    }

    // CALCULAR RESUMEN ACTUAL

    private ResumenCajaResponse resumenActual(
            Caja caja,
            String authorization
    ) {

        // CONSULTAR JORNADA EN MS-VENTAS

        JornadaVentaDTO jornada =
                ventaClient.consultarJornada(

                        caja.getId(),

                        authorization,

                        internalToken
                );

        validarJornada(
                caja,
                jornada
        );

        Long cantidadVentas =
                jornada.cantidadVentas();

        BigDecimal totalVentas =
                validarMontoRemoto(
                        jornada.totalVentas(),
                        "Total de ventas"
                );

        BigDecimal totalEfectivo =
                validarMontoRemoto(
                        jornada.totalEfectivo(),
                        "Total en efectivo"
                );

        BigDecimal totalYape =
                validarMontoRemoto(
                        jornada.totalYape(),
                        "Total en Yape"
                );

        BigDecimal totalDeuda =
                validarMontoRemoto(
                        jornada.totalDeuda(),
                        "Total de deuda"
                );

        if (totalDeuda.compareTo(totalVentas) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La deuda supera el total de ventas"
            );
        }

        // MOVIMIENTOS MANUALES DE CAJA

        List<MovimientoCaja> movimientos =
                movimientoRepository
                        .findByCaja_IdOrderByFechaHoraAscIdAsc(
                                caja.getId()
                        );

        BigDecimal totalIngresos =
                sumarMovimientos(
                        movimientos,
                        TipoMovimientoCaja.INGRESO
                );

        BigDecimal totalEgresos =
                sumarMovimientos(
                        movimientos,
                        TipoMovimientoCaja.EGRESO
                );

        // TOTAL COBRADO

        BigDecimal totalCobrado =
                totalEfectivo.add(totalYape);

        // EFECTIVO ESPERADO

        BigDecimal efectivoEsperado =
                caja.getFondoInicial()
                        .add(totalEfectivo)
                        .add(totalIngresos)
                        .subtract(totalEgresos);

        return new ResumenCajaResponse(

                caja.getId(),

                caja.getFecha(),

                caja.getEstado(),

                caja.getFondoInicial(),

                cantidadVentas,

                totalVentas,

                totalEfectivo,

                totalYape,

                totalCobrado,

                totalDeuda,

                totalIngresos,

                totalEgresos,

                efectivoEsperado,

                totalYape
        );
    }

    // CONSULTAR RESUMEN HISTORICO

    private ResumenCajaResponse resumenHistorico(
            Caja caja
    ) {

        if (caja.getCantidadVentas() == null
                || caja.getTotalVentas() == null
                || caja.getTotalEfectivo() == null
                || caja.getTotalYape() == null
                || caja.getTotalDeuda() == null
                || caja.getTotalIngresos() == null
                || caja.getTotalEgresos() == null
                || caja.getEfectivoEsperado() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El resumen histórico de la caja está incompleto"
            );
        }

        BigDecimal totalCobrado =
                caja.getTotalEfectivo()
                        .add(caja.getTotalYape());

        return new ResumenCajaResponse(

                caja.getId(),

                caja.getFecha(),

                caja.getEstado(),

                caja.getFondoInicial(),

                caja.getCantidadVentas(),

                caja.getTotalVentas(),

                caja.getTotalEfectivo(),

                caja.getTotalYape(),

                totalCobrado,

                caja.getTotalDeuda(),

                caja.getTotalIngresos(),

                caja.getTotalEgresos(),

                caja.getEfectivoEsperado(),

                caja.getTotalYape()
        );
    }

    // VALIDAR JORNADA RECIBIDA

    private void validarJornada(
            Caja caja,
            JornadaVentaDTO jornada
    ) {

        if (jornada == null
                || !Objects.equals(
                jornada.cajaId(),
                caja.getId()
        )
                || !Objects.equals(
                jornada.inventarioId(),
                caja.getInventarioId()
        )
                || !Objects.equals(
                jornada.fecha(),
                caja.getFecha()
        )
                || !Objects.equals(
                jornada.aperturaOperationKey(),
                caja.getAperturaOperationKey()
        )
                || jornada.cantidadVentas() == null
                || jornada.cantidadVentas() < 0
                || jornada.operacionesPendientes() == null
                || jornada.operacionesPendientes() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La jornada recibida no corresponde a la caja"
            );
        }

        boolean estadoValido =
                "ABIERTA".equals(jornada.estado())
                        || "CIERRE_EN_PROCESO".equals(jornada.estado())
                        || "CERRADA".equals(jornada.estado());

        if (!estadoValido) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Estado de jornada inválido"
            );
        }

        if (!"ABIERTA".equals(jornada.estado())
                && (
                caja.getCierreOperationKey() == null
                        || !Objects.equals(
                        jornada.cierreOperationKey(),
                        caja.getCierreOperationKey()
                )
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La operación de cierre no coincide"
            );
        }

        if ("CERRADA".equals(jornada.estado())
                && jornada.operacionesPendientes() != 0L) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La jornada cerrada presenta operaciones pendientes"
            );
        }
    }

    // SUMAR MOVIMIENTOS

    private BigDecimal sumarMovimientos(
            List<MovimientoCaja> movimientos,
            TipoMovimientoCaja tipo
    ) {

        return movimientos.stream()
                .filter(movimiento ->
                        movimiento.getTipo() == tipo
                )
                .map(MovimientoCaja::getMonto)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }

    // VALIDAR MONTOS

    private BigDecimal validarMontoRemoto(
            BigDecimal monto,
            String campo
    ) {

        if (monto == null || monto.signum() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    campo + " no disponible o inválido"
            );
        }

        return monto;
    }

    // VALIDAR TOKEN INTERNO

    private void validarTokenInterno() {

        if (internalToken == null
                || internalToken.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "La comunicación interna con ventas no está configurada"
            );
        }
    }

    // VALIDAR AUTORIZACION

    private void validarAuthorization(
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
    }
}
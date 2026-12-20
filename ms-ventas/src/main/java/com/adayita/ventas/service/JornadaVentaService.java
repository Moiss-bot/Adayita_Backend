package com.adayita.ventas.service;

import com.adayita.ventas.dto.AbrirJornadaRequest;
import com.adayita.ventas.dto.CerrarJornadaRequest;
import com.adayita.ventas.dto.JornadaVentaResponse;

import com.adayita.ventas.model.EstadoJornadaVenta;
import com.adayita.ventas.model.EstadoVenta;
import com.adayita.ventas.model.EstadoVentaOperacion;
import com.adayita.ventas.model.JornadaVenta;
import com.adayita.ventas.model.MetodoPago;
import com.adayita.ventas.model.Venta;

import com.adayita.ventas.repository.JornadaVentaRepository;
import com.adayita.ventas.repository.PagoRepository;
import com.adayita.ventas.repository.VentaOperacionRepository;
import com.adayita.ventas.repository.VentaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class JornadaVentaService {

    private static final ZoneId ZONA_PERU =
            ZoneId.of("America/Lima");

    private static final List<EstadoVentaOperacion> ESTADOS_PENDIENTES =
            List.of(
                    EstadoVentaOperacion.EN_PROCESO,
                    EstadoVentaOperacion.REQUIERE_REVISION
            );

    private final JornadaVentaRepository jornadaRepository;
    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;
    private final VentaOperacionRepository operacionRepository;
    private final JornadaAdmisionService admisionService;

    private final TransactionTemplate transaccion;

    public JornadaVentaService(
            JornadaVentaRepository jornadaRepository,
            VentaRepository ventaRepository,
            PagoRepository pagoRepository,
            VentaOperacionRepository operacionRepository,
            JornadaAdmisionService admisionService,
            PlatformTransactionManager transactionManager
    ) {
        this.jornadaRepository = jornadaRepository;
        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
        this.operacionRepository = operacionRepository;
        this.admisionService = admisionService;

        this.transaccion =
                new TransactionTemplate(transactionManager);

        this.transaccion.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );

        this.transaccion.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED
        );
    }

    // ABRIR JORNADA DE VENTAS

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public JornadaVentaResponse abrir(
            AbrirJornadaRequest request
    ) {

        validarApertura(request);

        admisionService.bloquearJornada();

        // VERIFICAR IDEMPOTENCIA

        JornadaVenta existente = jornadaRepository
                .findById(request.cajaId())
                .orElse(null);

        if (existente != null) {

            boolean coincide =
                    Objects.equals(
                            existente.getAperturaOperationKey(),
                            request.operationKey()
                    )
                            && Objects.equals(
                            existente.getInventarioId(),
                            request.inventarioId()
                    )
                            && Objects.equals(
                            existente.getFecha(),
                            request.fecha()
                    );

            if (!coincide) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La caja ya tiene una jornada diferente"
                );
            }

            return responderEstado(existente);
        }

        if (!request.fecha().equals(
                LocalDate.now(ZONA_PERU)
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Solo se puede abrir una jornada para la fecha actual"
            );
        }

        // VERIFICAR CLAVE DE APERTURA

        if (jornadaRepository
                .findByAperturaOperationKey(
                        request.operationKey()
                ).isPresent()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La clave de apertura ya fue utilizada"
            );
        }

        // VERIFICAR JORNADA DE LA FECHA

        if (request.inventarioId() != null
                && jornadaRepository.existsByFechaAndInventarioIdIsNotNull(request.fecha())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una jornada de ventas con inventario para esta fecha"
            );
        }

        // VERIFICAR JORNADAS SIN CERRAR

        List<JornadaVenta> activas =
                jornadaRepository.findAllByEstadoIn(
                        List.of(
                                EstadoJornadaVenta.ABIERTA,
                                EstadoJornadaVenta.CIERRE_EN_PROCESO
                        )
                );

        if (!activas.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Existe una jornada que todavía no ha sido cerrada"
            );
        }

        // VERIFICAR OPERACIONES ANTIGUAS PENDIENTES

        long pendientesAntiguas =
                operacionRepository.countByCajaIdIsNullAndEstadoIn(
                        ESTADOS_PENDIENTES
                );

        if (pendientesAntiguas > 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Existen operaciones antiguas pendientes de revisión"
            );
        }

        // CREAR JORNADA

        JornadaVenta jornada = new JornadaVenta();

        jornada.setCajaId(
                request.cajaId()
        );

        jornada.setInventarioId(
                request.inventarioId()
        );

        jornada.setFecha(
                request.fecha()
        );

        jornada.setAperturaOperationKey(
                request.operationKey()
        );

        jornada.setEstado(
                EstadoJornadaVenta.ABIERTA
        );

        jornada.setFechaApertura(
                Instant.now()
        );

        JornadaVenta guardada =
                jornadaRepository.saveAndFlush(jornada);

        return construirResponse(
                guardada,
                0L,
                totalesCero()
        );
    }

    // CERRAR JORNADA DE VENTAS

    public JornadaVentaResponse cerrar(
            Long cajaId,
            CerrarJornadaRequest request
    ) {

        validarCajaId(cajaId);

        if (request == null
                || request.operationKey() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La clave de cierre es obligatoria"
            );
        }

        // PRIMERA TRANSACCION:
        // BLOQUEAR NUEVAS VENTAS Y COBRANZAS

        transaccion.executeWithoutResult(status ->
                reservarCierre(
                        cajaId,
                        request.operationKey()
                )
        );

        // SEGUNDA TRANSACCION:
        // VERIFICAR OPERACIONES Y FINALIZAR CIERRE

        return Objects.requireNonNull(
                transaccion.execute(status ->
                        finalizarCierre(
                                cajaId,
                                request.operationKey()
                        )
                )
        );
    }

    // RESERVAR CIERRE

    private void reservarCierre(
            Long cajaId,
            UUID operationKey
    ) {

        admisionService.bloquearJornada();

        JornadaVenta jornada =
                obtenerJornada(cajaId);

        if (jornadaRepository.cierreArchivado(operationKey)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El cierre ya fue archivado por una reapertura");
        }

        // VERIFICAR IDEMPOTENCIA DEL CIERRE

        if (jornada.getCierreOperationKey() != null) {

            if (!Objects.equals(
                    jornada.getCierreOperationKey(),
                    operationKey
            )) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La jornada tiene otra operación de cierre"
                );
            }

            if (jornada.getEstado()
                    == EstadoJornadaVenta.CERRADA
                    || jornada.getEstado()
                    == EstadoJornadaVenta.CIERRE_EN_PROCESO) {

                return;
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Estado de cierre inconsistente"
            );
        }

        if (jornada.getEstado()
                != EstadoJornadaVenta.ABIERTA) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La jornada no está abierta"
            );
        }

        if (jornadaRepository
                .findByCierreOperationKey(operationKey)
                .isPresent()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La clave de cierre ya fue utilizada"
            );
        }

        jornada.setCierreOperationKey(
                operationKey
        );

        jornada.setFechaSolicitudCierre(
                Instant.now()
        );

        jornada.setEstado(
                EstadoJornadaVenta.CIERRE_EN_PROCESO
        );

        jornadaRepository.saveAndFlush(jornada);
    }

    // FINALIZAR CIERRE

    private JornadaVentaResponse finalizarCierre(
            Long cajaId,
            UUID operationKey
    ) {

        admisionService.bloquearJornada();

        JornadaVenta jornada =
                obtenerJornada(cajaId);

        if (!Objects.equals(
                jornada.getCierreOperationKey(),
                operationKey
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La clave no corresponde al cierre"
            );
        }

        // DEVOLVER CIERRE EXISTENTE

        if (jornada.getEstado()
                == EstadoJornadaVenta.CERRADA) {

            return construirResponse(
                    jornada,
                    0L,
                    totalesGuardados(jornada)
            );
        }

        if (jornada.getEstado()
                != EstadoJornadaVenta.CIERRE_EN_PROCESO) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La jornada no se encuentra en proceso de cierre"
            );
        }

        // VERIFICAR OPERACIONES PENDIENTES

        long pendientes =
                contarPendientes(cajaId);

        if (pendientes > 0) {

            return construirResponse(
                    jornada,
                    pendientes,
                    null
            );
        }

        // PROTECCION ADICIONAL ANTE VENTAS INCONSISTENTES

        long ventasEnProceso =
                ventaRepository.countByCajaIdAndEstado(
                        cajaId,
                        EstadoVenta.EN_PROCESO
                );

        long ventasEnRevision =
                ventaRepository.countByCajaIdAndEstado(
                        cajaId,
                        EstadoVenta.REQUIERE_REVISION
                );

        if (ventasEnProceso > 0
                || ventasEnRevision > 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Existen ventas sin finalizar que requieren revisión"
            );
        }

        // CALCULAR TOTALES DEFINITIVOS

        Totales totales =
                calcularTotales(cajaId);

        jornada.setCantidadVentas(
                totales.cantidadVentas()
        );

        jornada.setTotalVentas(
                totales.totalVentas()
        );

        jornada.setTotalEfectivo(
                totales.totalEfectivo()
        );

        jornada.setTotalYape(
                totales.totalYape()
        );

        jornada.setTotalDeuda(
                totales.totalDeuda()
        );

        jornada.setFechaCierre(
                Instant.now()
        );

        jornada.setEstado(
                EstadoJornadaVenta.CERRADA
        );

        JornadaVenta guardada =
                jornadaRepository.saveAndFlush(jornada);

        return construirResponse(
                guardada,
                0L,
                totales
        );
    }

    // CONSULTAR JORNADA

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public JornadaVentaResponse consultar(
            Long cajaId
    ) {

        validarCajaId(cajaId);

        JornadaVenta jornada =
                obtenerJornada(cajaId);

        // SI ESTA CERRADA, DEVOLVER TOTALES HISTORICOS

        if (jornada.getEstado()
                == EstadoJornadaVenta.CERRADA) {

            return construirResponse(
                    jornada,
                    0L,
                    totalesGuardados(jornada)
            );
        }

        // SI ESTA ABIERTA, CALCULAR TOTALES ACTUALES

        return construirResponse(
                jornada,
                contarPendientes(cajaId),
                calcularTotales(cajaId)
        );
    }

    // CALCULAR TOTALES DE LA JORNADA

    private Totales calcularTotales(
            Long cajaId
    ) {

        List<Venta> ventas =
                ventaRepository.findByCajaIdAndEstado(
                        cajaId,
                        EstadoVenta.CONFIRMADA
                );

        BigDecimal totalVentas =
                BigDecimal.ZERO;

        BigDecimal totalDeuda =
                BigDecimal.ZERO;

        for (Venta venta : ventas) {

            totalVentas = totalVentas.add(
                    venta.getTotal()
            );

            BigDecimal totalPagado =
                    ceroSiNull(
                            pagoRepository.sumarPagosPorVenta(
                                    venta.getId()
                            )
                    );

            BigDecimal deuda =
                    venta.getTotal().subtract(
                            totalPagado
                    );

            if (deuda.signum() < 0) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Se detectó una venta con pagos superiores a su total"
                );
            }

            totalDeuda =
                    totalDeuda.add(deuda);
        }

        // EFECTIVO RECIBIDO EN ESTA CAJA

        BigDecimal totalEfectivo =
                ceroSiNull(
                        pagoRepository.sumarPagosPorCajaYMetodo(
                                cajaId,
                                MetodoPago.EFECTIVO
                        )
                );

        // YAPE RECIBIDO EN ESTA CAJA

        BigDecimal totalYape =
                ceroSiNull(
                        pagoRepository.sumarPagosPorCajaYMetodo(
                                cajaId,
                                MetodoPago.YAPE
                        )
                );

        return new Totales(
                (long) ventas.size(),
                totalVentas,
                totalEfectivo,
                totalYape,
                totalDeuda
        );
    }

    // RECUPERAR LOS TOTALES GUARDADOS AL CIERRE

    private Totales totalesGuardados(
            JornadaVenta jornada
    ) {

        return new Totales(
                jornada.getCantidadVentas(),
                jornada.getTotalVentas(),
                jornada.getTotalEfectivo(),
                jornada.getTotalYape(),
                jornada.getTotalDeuda()
        );
    }

    // TOTALES INICIALES

    private Totales totalesCero() {

        return new Totales(
                0L,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );
    }

    // CONTAR OPERACIONES PENDIENTES

    private long contarPendientes(
            Long cajaId
    ) {

        long pendientesCaja =
                operacionRepository.countByCajaIdAndEstadoIn(
                        cajaId,
                        ESTADOS_PENDIENTES
                );

        long pendientesAntiguas =
                operacionRepository.countByCajaIdIsNullAndEstadoIn(
                        ESTADOS_PENDIENTES
                );

        return pendientesCaja + pendientesAntiguas;
    }

    // BUSCAR JORNADA

    private JornadaVenta obtenerJornada(
            Long cajaId
    ) {

        return jornadaRepository.findById(cajaId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Jornada de ventas no encontrada"
                        )
                );
    }

    // RESPONDER ESTADO DE UNA JORNADA EXISTENTE

    private JornadaVentaResponse responderEstado(
            JornadaVenta jornada
    ) {

        if (jornada.getEstado()
                == EstadoJornadaVenta.CERRADA) {

            return construirResponse(
                    jornada,
                    0L,
                    totalesGuardados(jornada)
            );
        }

        return construirResponse(
                jornada,
                contarPendientes(jornada.getCajaId()),
                null
        );
    }

    // CONSTRUIR RESPONSE

    private JornadaVentaResponse construirResponse(
            JornadaVenta jornada,
            Long pendientes,
            Totales totales
    ) {

        return new JornadaVentaResponse(

                jornada.getCajaId(),

                jornada.getInventarioId(),

                jornada.getFecha(),

                jornada.getEstado(),

                jornada.getAperturaOperationKey(),

                jornada.getCierreOperationKey(),

                jornada.getFechaApertura(),

                jornada.getFechaSolicitudCierre(),

                jornada.getFechaCierre(),

                pendientes,

                totales == null
                        ? null
                        : totales.cantidadVentas(),

                totales == null
                        ? null
                        : totales.totalVentas(),

                totales == null
                        ? null
                        : totales.totalEfectivo(),

                totales == null
                        ? null
                        : totales.totalYape(),

                totales == null
                        ? null
                        : totales.totalDeuda()
        );
    }

    // VALIDACIONES

    private void validarApertura(
            AbrirJornadaRequest request
    ) {

        if (request == null
                || request.operationKey() == null
                || request.cajaId() == null
                || request.cajaId() <= 0
                || (request.inventarioId() != null && request.inventarioId() <= 0)
                || request.fecha() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos de apertura son inválidos"
            );
        }
    }

    private void validarCajaId(Long cajaId) {

        if (cajaId == null || cajaId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identificador de caja inválido"
            );
        }
    }

    private BigDecimal ceroSiNull(
            BigDecimal valor
    ) {

        return valor == null
                ? BigDecimal.ZERO
                : valor;
    }

    // TOTALES INTERNOS

    private record Totales(

            Long cantidadVentas,

            BigDecimal totalVentas,

            BigDecimal totalEfectivo,

            BigDecimal totalYape,

            BigDecimal totalDeuda

    ) {
    }
}
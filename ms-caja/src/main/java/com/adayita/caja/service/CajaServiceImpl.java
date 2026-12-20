package com.adayita.caja.service;

import com.adayita.caja.client.InventarioClient;
import com.adayita.caja.client.VentaClient;

import com.adayita.caja.dto.AbrirJornadaRequest;
import com.adayita.caja.dto.AperturaCajaRequest;
import com.adayita.caja.dto.CajaResponse;
import com.adayita.caja.dto.CerrarJornadaRequest;
import com.adayita.caja.dto.CierreCajaRequest;
import com.adayita.caja.dto.CierreInventarioRequest;
import com.adayita.caja.dto.InventarioDTO;
import com.adayita.caja.dto.InventarioInicialRequest;
import com.adayita.caja.dto.InventarioOperacionDTO;
import com.adayita.caja.dto.JornadaVentaDTO;
import com.adayita.caja.dto.ResumenCajaResponse;

import com.adayita.caja.mapper.CajaMapper;

import com.adayita.caja.model.Caja;
import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.PeruTime;
import com.adayita.caja.model.TipoCaja;

import com.adayita.caja.repository.CajaRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class CajaServiceImpl implements CajaService {

    private final CajaRepository repository;
    private final CajaMapper mapper;

    private final InventarioClient inventarioClient;
    private final VentaClient ventaClient;

    private final CajaPersistenciaService persistencia;
    private final CajaResumenService resumenService;
    private final InventarioVerificacionService verificacion;

    private final String internalToken;
    private final String inventarioToken;

    public CajaServiceImpl(
            CajaRepository repository,
            CajaMapper mapper,
            InventarioClient inventarioClient,
            VentaClient ventaClient,
            CajaPersistenciaService persistencia,
            CajaResumenService resumenService,
            InventarioVerificacionService verificacion,

            @Value("${caja.internal.token:}")
            String internalToken,

            @Value("${caja.inventario-token:}")
            String inventarioToken
    ) {

        this.repository = repository;
        this.mapper = mapper;
        this.inventarioClient = inventarioClient;
        this.ventaClient = ventaClient;
        this.persistencia = persistencia;
        this.resumenService = resumenService;
        this.verificacion = verificacion;
        this.internalToken = internalToken;
        this.inventarioToken = inventarioToken;
    }

    // ABRIR CAJA, INVENTARIO Y VENTAS

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public CajaResponse abrirCaja(
            AperturaCajaRequest request,
            Long usuarioId,
            String usuarioNombre,
            String authorization
    ) {

        validarAuthorization(authorization);

        validarTokenInterno();

        // RESERVAR APERTURA

        Caja caja = persistencia.reservarApertura(
                request,
                usuarioId,
                usuarioNombre
        );

        // IDEMPOTENCIA

        if (caja.getFechaApertura() != null) {

            return mapper.toResponse(caja);
        }

        if (!caja.getFecha().equals(PeruTime.hoy())) {

            persistencia.marcarRevision(

                    caja.getId(),

                    request.operationKey(),

                    "Apertura pendiente de una jornada anterior"
            );

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La apertura pertenece a una jornada anterior"
            );
        }

        try {

            if (caja.getTipo() == TipoCaja.COBRANZAS) {
                JornadaVentaDTO jornada = ventaClient.abrirJornada(
                        authorization, internalToken,
                        new AbrirJornadaRequest(caja.getAperturaOperationKey(),
                                caja.getId(), null, caja.getFecha()));
                validarAperturaJornada(caja, null, jornada);
                return mapper.toResponse(persistencia.confirmarApertura(
                        caja.getId(), request.operationKey(), null, jornada.fechaApertura()));
            }

            // PREPARAR INVENTARIO INICIAL

            InventarioInicialRequest solicitudInventario =
                    new InventarioInicialRequest(

                            caja.getAperturaOperationKey(),

                            caja.getCuartosIniciales() / 4,

                            caja.getStockMinimo() / 4
                    );

            // ABRIR INVENTARIO

            InventarioOperacionDTO movimiento =
                    inventarioClient.registrarInicial(

                            authorization,

                            inventarioToken,

                            solicitudInventario
                    );

            if (movimiento == null
                    || movimiento.inventarioId() == null
                    || movimiento.inventarioId() <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Respuesta de inventario inválida"
                );
            }

            // CONSULTAR INVENTARIO REGISTRADO

            InventarioDTO inventario =
                    inventarioClient.obtenerInventario(

                            movimiento.inventarioId(),

                            authorization
                    );

            // VERIFICAR APERTURA DE INVENTARIO

            verificacion.validarApertura(
                    caja,
                    movimiento,
                    inventario
            );

            // PREPARAR APERTURA DE JORNADA DE VENTAS

            AbrirJornadaRequest solicitudJornada =
                    new AbrirJornadaRequest(

                            caja.getAperturaOperationKey(),

                            caja.getId(),

                            inventario.id(),

                            caja.getFecha()
                    );

            // ABRIR JORNADA EN MS-VENTAS

            JornadaVentaDTO jornada =
                    ventaClient.abrirJornada(

                            authorization,

                            internalToken,

                            solicitudJornada
                    );

            // VERIFICAR APERTURA DE VENTAS

            validarAperturaJornada(
                    caja,
                    inventario.id(),
                    jornada
            );

            // CONFIRMAR APERTURA DE CAJA

            Caja confirmada =
                    persistencia.confirmarApertura(

                            caja.getId(),

                            request.operationKey(),

                            inventario.id(),

                            inventario.fechaApertura()
                    );

            return mapper.toResponse(confirmada);

        } catch (RuntimeException ex) {

            marcarRevision(

                    caja.getId(),

                    request.operationKey(),

                    "No se pudo confirmar la apertura coordinada",

                    ex
            );

            throw errorCoordinacion(ex);
        }
    }

    // CERRAR CAJA, VENTAS E INVENTARIO

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public CajaResponse cerrarCaja(
            Long id,
            CierreCajaRequest request,
            Long usuarioId,
            String usuarioNombre,
            String authorization
    ) {

        validarAuthorization(authorization);

        validarTokenInterno();

        // RESERVAR CIERRE

        Caja caja = persistencia.reservarCierre(

                id,

                request,

                usuarioId,

                usuarioNombre
        );

        // IDEMPOTENCIA

        if (caja.getEstado() == EstadoCaja.CERRADA) {

            return mapper.toResponse(caja);
        }

        JornadaVentaDTO jornada;

        try {

            // BLOQUEAR NUEVAS VENTAS Y COBRANZAS

            jornada = ventaClient.cerrarJornada(

                    caja.getId(),

                    authorization,

                    internalToken,

                    new CerrarJornadaRequest(
                            caja.getCierreOperationKey()
                    )
            );

            // VERIFICAR RESPUESTA DE VENTAS

            validarCierreJornada(
                    caja,
                    jornada
            );

        } catch (RuntimeException ex) {

            marcarRevision(

                    caja.getId(),

                    request.operationKey(),

                    "No se pudo confirmar el cierre de ventas",

                    ex
            );

            throw errorCoordinacion(ex);
        }

        // ESPERAR OPERACIONES PREVIAMENTE RESERVADAS

        if ("CIERRE_EN_PROCESO".equals(
                jornada.estado()
        )) {

            throw new ResponseStatusException(

                    HttpStatus.CONFLICT,

                    "Existen "
                            + jornada.operacionesPendientes()
                            + " operaciones de venta pendientes. "
                            + "Reintente el cierre con la misma clave de operación"
            );
        }

        try {

            if (caja.getTipo() == TipoCaja.COBRANZAS) {
                return mapper.toResponse(persistencia.confirmarCierre(
                        caja.getId(), request.operationKey(), jornada, jornada.fechaCierre()));
            }

            // PREPARAR CIERRE DE INVENTARIO

            CierreInventarioRequest solicitudInventario =
                    new CierreInventarioRequest(

                            caja.getCierreOperationKey()
                    );

            // CERRAR INVENTARIO

            InventarioOperacionDTO movimiento =
                    inventarioClient.cerrarInventario(

                            caja.getInventarioId(),

                            authorization,

                            inventarioToken,

                            solicitudInventario
                    );

            // CONSULTAR INVENTARIO CERRADO

            InventarioDTO inventario =
                    inventarioClient.obtenerInventario(

                            caja.getInventarioId(),

                            authorization
                    );

            // VERIFICAR CIERRE DE INVENTARIO

            verificacion.validarCierre(

                    caja,

                    movimiento,

                    inventario
            );

            // CONFIRMAR CIERRE DEFINITIVO DE CAJA

            Caja confirmada =
                    persistencia.confirmarCierre(

                            caja.getId(),

                            request.operationKey(),

                            jornada,

                            inventario.fechaCierre()
                    );

            return mapper.toResponse(confirmada);

        } catch (RuntimeException ex) {

            marcarRevision(

                    caja.getId(),

                    request.operationKey(),

                    "No se pudo confirmar el cierre coordinado",

                    ex
            );

            throw errorCoordinacion(ex);
        }
    }

    // VALIDAR APERTURA DE JORNADA

    private void validarAperturaJornada(
            Caja caja,
            Long inventarioId,
            JornadaVentaDTO jornada
    ) {

        validarIdentidadJornada(

                caja,

                inventarioId,

                jornada
        );

        if (!"ABIERTA".equals(jornada.estado())
                || jornada.fechaApertura() == null
                || jornada.cierreOperationKey() != null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo verificar la apertura de ventas"
            );
        }
    }

    // VALIDAR CIERRE DE JORNADA

    private void validarCierreJornada(
            Caja caja,
            JornadaVentaDTO jornada
    ) {

        validarIdentidadJornada(

                caja,

                caja.getInventarioId(),

                jornada
        );

        if (!Objects.equals(
                jornada.cierreOperationKey(),
                caja.getCierreOperationKey()
        )
                || jornada.fechaSolicitudCierre() == null
                || jornada.operacionesPendientes() == null
                || jornada.operacionesPendientes() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La operación de cierre de ventas no coincide"
            );
        }

        if ("CIERRE_EN_PROCESO".equals(
                jornada.estado()
        )) {

            if (jornada.operacionesPendientes() <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Estado pendiente inconsistente"
                );
            }

            return;
        }

        if (!"CERRADA".equals(jornada.estado())
                || jornada.fechaCierre() == null
                || jornada.operacionesPendientes() != 0L
                || jornada.cantidadVentas() == null
                || jornada.cantidadVentas() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La jornada de ventas no está cerrada correctamente"
            );
        }

        validarMonto(jornada.totalVentas());
        validarMonto(jornada.totalEfectivo());
        validarMonto(jornada.totalYape());
        validarMonto(jornada.totalDeuda());

        if (jornada.totalDeuda().compareTo(
                jornada.totalVentas()
        ) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Los totales de ventas son inconsistentes"
            );
        }
    }

    // VALIDAR IDENTIDAD DE LA JORNADA

    private void validarIdentidadJornada(
            Caja caja,
            Long inventarioId,
            JornadaVentaDTO jornada
    ) {

        if (jornada == null
                || !Objects.equals(
                jornada.cajaId(),
                caja.getId()
        )
                || !Objects.equals(
                jornada.inventarioId(),
                inventarioId
        )
                || !Objects.equals(
                jornada.fecha(),
                caja.getFecha()
        )
                || !Objects.equals(
                jornada.aperturaOperationKey(),
                caja.getAperturaOperationKey()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La jornada de ventas no corresponde a la caja"
            );
        }
    }

    // CONSULTAR CAJA ACTUAL

    @Override
    @Transactional(readOnly = true)
    public CajaResponse obtenerActual() {

        List<Caja> activas =
                repository.findAllByEstadoInOrderByFechaDescIdDesc(

                        List.of(

                                EstadoCaja.APERTURA_EN_PROCESO,

                                EstadoCaja.ABIERTA,

                                EstadoCaja.CIERRE_EN_PROCESO,

                                EstadoCaja.REQUIERE_REVISION
                        )
                );

        if (activas.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No existe una caja activa"
            );
        }

        if (activas.size() > 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Existe más de una caja activa"
            );
        }

        return mapper.toResponse(
                activas.getFirst()
        );
    }

    // CONSULTAR CAJA POR ID

    @Override
    @Transactional(readOnly = true)
    public CajaResponse obtenerPorId(
            Long id
    ) {

        return mapper.toResponse(
                persistencia.obtenerPorId(id)
        );
    }

    // CONSULTAR CAJA POR FECHA

    @Override
    @Transactional(readOnly = true)
    public CajaResponse obtenerPorFecha(
            LocalDate fecha
    ) {

        if (fecha == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha es obligatoria"
            );
        }

        Caja caja = repository.findFirstByFechaOrderByIdDesc(fecha)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "No existe una caja para esta fecha"
                        )
                );

        return mapper.toResponse(caja);
    }

    // LISTAR HISTORIAL DE CAJAS

    @Override
    @Transactional(readOnly = true)
    public List<CajaResponse> listarCajas(
            LocalDate desde,
            LocalDate hasta
    ) {

        if (desde == null && hasta == null) {

            return mapper.toResponseList(
                    repository.findAllByOrderByFechaDescIdDesc()
            );
        }

        if (desde == null
                || hasta == null
                || desde.isAfter(hasta)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El rango de fechas es inválido"
            );
        }

        return mapper.toResponseList(

                repository.findByFechaBetweenOrderByFechaDescIdDesc(

                        desde,

                        hasta
                )
        );
    }

    // CONSULTAR RESUMEN

    @Override
    public ResumenCajaResponse consultarResumen(
            Long id,
            String authorization
    ) {

        return resumenService.consultarResumen(

                id,

                authorization
        );
    }

    // MARCAR OPERACION PARA REVISION

    private void marcarRevision(
            Long cajaId,
            UUID operationKey,
            String mensaje,
            RuntimeException error
    ) {

        try {

            persistencia.marcarRevision(

                    cajaId,

                    operationKey,

                    mensaje
            );

        } catch (RuntimeException persistenciaError) {

            error.addSuppressed(
                    persistenciaError
            );
        }
    }

    // MANEJAR ERRORES DE COORDINACION

    private RuntimeException errorCoordinacion(
            RuntimeException error
    ) {

        if (error instanceof ResponseStatusException) {

            return error;
        }

        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "No se pudo completar la operación coordinada. "
                        + "Reintente con la misma clave de operación",
                error
        );
    }

    // VALIDAR MONTOS

    private void validarMonto(
            BigDecimal monto
    ) {

        if (monto == null || monto.signum() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Monto de jornada inválido"
            );
        }
    }

    // VALIDAR TOKENS INTERNOS

    private void validarTokenInterno() {

        if (internalToken == null
                || internalToken.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "La comunicación interna con ventas no está configurada"
            );
        }

        if (inventarioToken == null
                || inventarioToken.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "La comunicación interna con inventario no está configurada"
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
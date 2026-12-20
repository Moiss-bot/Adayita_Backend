package com.adayita.caja.service;

import com.adayita.caja.dto.AperturaCajaRequest;
import com.adayita.caja.dto.CierreCajaRequest;
import com.adayita.caja.dto.JornadaVentaDTO;

import com.adayita.caja.model.Caja;
import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.MovimientoCaja;
import com.adayita.caja.model.PeruTime;
import com.adayita.caja.model.TipoMovimientoCaja;
import com.adayita.caja.model.TipoCaja;

import com.adayita.caja.repository.CajaRepository;
import com.adayita.caja.repository.MovimientoCajaRepository;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class CajaPersistenciaService {

    private static final long LOCK_APERTURA =
            0x4144415943414A41L;

    private final CajaRepository repository;
    private final MovimientoCajaRepository movimientoRepository;
    private final EntityManager entityManager;

    public CajaPersistenciaService(
            CajaRepository repository,
            MovimientoCajaRepository movimientoRepository,
            EntityManager entityManager
    ) {
        this.repository = repository;
        this.movimientoRepository = movimientoRepository;
        this.entityManager = entityManager;
    }

    // RESERVAR APERTURA

    @Transactional
    public Caja reservarApertura(
            AperturaCajaRequest request,
            Long usuarioId,
            String usuarioNombre
    ) {

        validarTrabajador(usuarioId, usuarioNombre);

        validarSolicitudApertura(request);

        int cuartosIniciales = Math.multiplyExact(
                request.cantidadPollos(),
                4
        );

        int stockMinimo = Math.multiplyExact(
                request.stockMinimoPollos(),
                4
        );

        bloquearApertura();

        var existente = repository.findByAperturaOperationKey(
                request.operationKey()
        );

        // IDEMPOTENCIA DE APERTURA

        if (existente.isPresent()) {

            Caja caja = existente.get();

            boolean mismosDatos =
                    Objects.equals(
                            caja.getUsuarioAperturaId(),
                            usuarioId
                    )
                            && caja.getTipo() == request.tipo()
                            && caja.getFondoInicial()
                            .compareTo(request.fondoInicial()) == 0
                            && Objects.equals(
                            caja.getCuartosIniciales(),
                            cuartosIniciales
                    )
                            && Objects.equals(
                            caja.getStockMinimo(),
                            stockMinimo
                    );

            if (!mismosDatos) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La clave pertenece a otra apertura"
                );
            }

            return caja;
        }

        LocalDate fecha = PeruTime.hoy();

        if (request.tipo() == TipoCaja.VENTAS
                && repository.existsByFechaAndTipo(fecha, TipoCaja.VENTAS)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una caja de ventas para esta fecha. Abra una caja de cobranzas."
            );
        }

        List<Caja> pendientes =
                repository.findAllByEstadoInOrderByFechaDescIdDesc(
                        List.of(
                                EstadoCaja.APERTURA_EN_PROCESO,
                                EstadoCaja.ABIERTA,
                                EstadoCaja.CIERRE_EN_PROCESO,
                                EstadoCaja.REQUIERE_REVISION
                        )
                );

        if (!pendientes.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Existe una caja abierta o pendiente de revisión"
            );
        }

        Caja caja = new Caja();

        caja.setFecha(fecha);
        caja.setTipo(request.tipo());
        caja.setAperturaOperationKey(request.operationKey());
        caja.setFondoInicial(request.fondoInicial());
        caja.setCuartosIniciales(cuartosIniciales);
        caja.setStockMinimo(stockMinimo);
        caja.setUsuarioAperturaId(usuarioId);
        caja.setUsuarioAperturaNombre(usuarioNombre.strip());

        caja.setEstado(
                EstadoCaja.APERTURA_EN_PROCESO
        );

        return repository.saveAndFlush(caja);
    }

    // CONFIRMAR APERTURA

    @Transactional
    public Caja confirmarApertura(
            Long cajaId,
            UUID operationKey,
            Long inventarioId,
            Instant fechaApertura
    ) {

        Caja caja = obtenerBloqueada(cajaId);

        if (!Objects.equals(
                caja.getAperturaOperationKey(),
                operationKey
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La clave de apertura no coincide"
            );
        }

        if (fechaApertura == null
                || (caja.getTipo() == TipoCaja.VENTAS && (inventarioId == null || inventarioId <= 0))
                || (caja.getTipo() == TipoCaja.COBRANZAS && inventarioId != null)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Datos de apertura de inventario inválidos"
            );
        }

        if (caja.getFechaApertura() != null) {

            if (!Objects.equals(
                    caja.getInventarioId(),
                    inventarioId
            )) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La caja ya está vinculada a otro inventario"
                );
            }

            return caja;
        }

        boolean aperturaPendiente =
                caja.getEstado() == EstadoCaja.APERTURA_EN_PROCESO
                        || (
                        caja.getEstado() == EstadoCaja.REQUIERE_REVISION
                                && caja.getCierreOperationKey() == null
                );

        if (!aperturaPendiente) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede confirmar la apertura"
            );
        }

        LocalDate fechaInventario =
                fechaApertura.atZone(PeruTime.ZONE)
                        .toLocalDate();

        if (!caja.getFecha().equals(fechaInventario)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La fecha de apertura no coincide"
            );
        }

        caja.setInventarioId(inventarioId);
        caja.setFechaApertura(fechaApertura);
        caja.setEstado(EstadoCaja.ABIERTA);
        caja.setMensajeError(null);

        return repository.saveAndFlush(caja);
    }

    // RESERVAR CIERRE

    @Transactional
    public Caja reservarCierre(
            Long id,
            CierreCajaRequest request,
            Long usuarioId,
            String usuarioNombre
    ) {

        validarTrabajador(usuarioId, usuarioNombre);

        validarSolicitudCierre(request);

        Caja caja = obtenerBloqueada(id);

        // A previous closing operation must never close this reopened box again.
        if (repository.cierreArchivado(request.operationKey())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este cierre ya fue archivado por una reapertura");
        }

        String observacion =
                normalizar(request.observacion());

        // IDEMPOTENCIA DEL CIERRE

        if (caja.getCierreOperationKey() != null) {

            boolean mismosDatos =
                    Objects.equals(
                            caja.getCierreOperationKey(),
                            request.operationKey()
                    )
                            && Objects.equals(
                            caja.getUsuarioCierreId(),
                            usuarioId
                    )
                            && caja.getEfectivoContado()
                            .compareTo(request.efectivoContado()) == 0
                            && caja.getYapeVerificado()
                            .compareTo(request.yapeVerificado()) == 0
                            && Objects.equals(
                            caja.getObservacion(),
                            observacion
                    );

            if (!mismosDatos) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Existe otra solicitud de cierre"
                );
            }

            return caja;
        }

        if (caja.getEstado() != EstadoCaja.ABIERTA) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La caja no se encuentra abierta"
            );
        }

        if (caja.getTipo() == TipoCaja.VENTAS && caja.getInventarioId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La caja no tiene inventario vinculado"
            );
        }

        if (repository.findByCierreOperationKey(
                request.operationKey()
        ).isPresent()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La clave ya pertenece a otro cierre"
            );
        }

        caja.setCierreOperationKey(
                request.operationKey()
        );

        caja.setEfectivoContado(
                request.efectivoContado()
        );

        caja.setYapeVerificado(
                request.yapeVerificado()
        );

        caja.setUsuarioCierreId(usuarioId);
        caja.setUsuarioCierreNombre(usuarioNombre.strip());
        caja.setFechaSolicitudCierre(PeruTime.ahora());
        caja.setObservacion(observacion);

        caja.setEstado(
                EstadoCaja.CIERRE_EN_PROCESO
        );

        return repository.saveAndFlush(caja);
    }

    // CONFIRMAR CIERRE DEFINITIVO

    @Transactional
    public Caja confirmarCierre(
            Long cajaId,
            UUID operationKey,
            JornadaVentaDTO jornada,
            Instant fechaCierreInventario
    ) {

        Caja caja = obtenerBloqueada(cajaId);

        if (operationKey == null
                || !Objects.equals(
                caja.getCierreOperationKey(),
                operationKey
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La clave de cierre no coincide"
            );
        }

        // DEVOLVER CIERRE EXISTENTE

        if (caja.getEstado() == EstadoCaja.CERRADA) {
            return caja;
        }

        boolean cierrePendiente =
                caja.getEstado() == EstadoCaja.CIERRE_EN_PROCESO
                        || caja.getEstado()
                        == EstadoCaja.REQUIERE_REVISION;

        if (!cierrePendiente) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La caja no se encuentra en proceso de cierre"
            );
        }

        // VERIFICAR CIERRE REMOTO

        validarJornadaCerrada(
                caja,
                jornada,
                operationKey
        );

        if (fechaCierreInventario == null
                || caja.getFechaApertura() == null
                || fechaCierreInventario.isBefore(
                caja.getFechaApertura()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Fecha de cierre de inventario inválida"
            );
        }

        // OBTENER MOVIMIENTOS MANUALES

        List<MovimientoCaja> movimientos =
                movimientoRepository
                        .findByCaja_IdOrderByFechaHoraAscIdAsc(
                                cajaId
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

        // CALCULAR EFECTIVO ESPERADO

        BigDecimal efectivoEsperado =
                caja.getFondoInicial()
                        .add(jornada.totalEfectivo())
                        .add(totalIngresos)
                        .subtract(totalEgresos);

        // CALCULAR DIFERENCIAS

        BigDecimal diferenciaEfectivo =
                caja.getEfectivoContado()
                        .subtract(efectivoEsperado);

        BigDecimal diferenciaYape =
                caja.getYapeVerificado()
                        .subtract(jornada.totalYape());

        // GUARDAR TOTALES HISTORICOS

        caja.setCantidadVentas(
                jornada.cantidadVentas()
        );

        caja.setTotalVentas(
                jornada.totalVentas()
        );

        caja.setTotalEfectivo(
                jornada.totalEfectivo()
        );

        caja.setTotalYape(
                jornada.totalYape()
        );

        caja.setTotalDeuda(
                jornada.totalDeuda()
        );

        caja.setTotalIngresos(totalIngresos);
        caja.setTotalEgresos(totalEgresos);

        caja.setEfectivoEsperado(
                efectivoEsperado
        );

        caja.setDiferenciaEfectivo(
                diferenciaEfectivo
        );

        caja.setDiferenciaYape(
                diferenciaYape
        );

        caja.setFechaCierre(
                PeruTime.ahora()
        );

        caja.setEstado(
                EstadoCaja.CERRADA
        );

        caja.setMensajeError(null);

        return repository.saveAndFlush(caja);
    }

    // VALIDAR JORNADA CERRADA

    private void validarJornadaCerrada(
            Caja caja,
            JornadaVentaDTO jornada,
            UUID operationKey
    ) {

        if (jornada == null
                || !"CERRADA".equals(jornada.estado())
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
                || !Objects.equals(
                jornada.cierreOperationKey(),
                operationKey
        )
                || jornada.fechaCierre() == null
                || jornada.operacionesPendientes() == null
                || jornada.operacionesPendientes() != 0L
                || jornada.cantidadVentas() == null
                || jornada.cantidadVentas() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo verificar el cierre de ventas"
            );
        }

        validarMontoRemoto(jornada.totalVentas());
        validarMontoRemoto(jornada.totalEfectivo());
        validarMontoRemoto(jornada.totalYape());
        validarMontoRemoto(jornada.totalDeuda());

        if (jornada.totalDeuda().compareTo(
                jornada.totalVentas()
        ) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La deuda supera el total de ventas de la jornada"
            );
        }
    }

    // SUMAR MOVIMIENTOS MANUALES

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

    // MARCAR OPERACION PARA REVISION

    @Transactional
    public void marcarRevision(
            Long cajaId,
            UUID operationKey,
            String mensaje
    ) {

        Caja caja = obtenerBloqueada(cajaId);

        boolean aperturaPendiente =
                (
                        caja.getEstado() == EstadoCaja.APERTURA_EN_PROCESO
                                || (
                                caja.getEstado() == EstadoCaja.REQUIERE_REVISION
                                        && caja.getCierreOperationKey() == null
                        )
                )
                        && Objects.equals(
                        caja.getAperturaOperationKey(),
                        operationKey
                );

        boolean cierrePendiente =
                (
                        caja.getEstado() == EstadoCaja.CIERRE_EN_PROCESO
                                || (
                                caja.getEstado() == EstadoCaja.REQUIERE_REVISION
                                        && caja.getCierreOperationKey() != null
                        )
                )
                        && Objects.equals(
                        caja.getCierreOperationKey(),
                        operationKey
                );

        if (!aperturaPendiente && !cierrePendiente) {
            return;
        }

        caja.setEstado(
                EstadoCaja.REQUIERE_REVISION
        );

        String error = mensaje == null || mensaje.isBlank()
                ? "Operación pendiente de verificación"
                : mensaje.strip();

        if (error.length() > 500) {
            error = error.substring(0, 500);
        }

        caja.setMensajeError(error);

        repository.saveAndFlush(caja);
    }

    // OBTENER CAJA

    @Transactional(readOnly = true)
    public Caja obtenerPorId(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Caja no encontrada"
                        )
                );
    }

    // BLOQUEAR CAJA

    private Caja obtenerBloqueada(Long id) {

        return repository.findOneById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Caja no encontrada"
                        )
                );
    }

    // BLOQUEAR APERTURAS SIMULTANEAS

    private void bloquearApertura() {

        entityManager.createNativeQuery(
                        "SELECT 1 FROM pg_advisory_xact_lock(:clave)"
                )
                .setParameter("clave", LOCK_APERTURA)
                .getSingleResult();
    }

    // VALIDAR SOLICITUD DE APERTURA

    private void validarSolicitudApertura(
            AperturaCajaRequest request
    ) {

        if (request == null
                || request.operationKey() == null
                || request.cantidadPollos() == null
                || request.cantidadPollos() < 0
                || request.cantidadPollos() > Integer.MAX_VALUE / 4
                || request.stockMinimoPollos() == null
                || request.stockMinimoPollos() < 0
                || request.stockMinimoPollos() > Integer.MAX_VALUE / 4
                || request.fondoInicial() == null
                || request.fondoInicial().signum() < 0
                || (request.tipo() == TipoCaja.COBRANZAS
                    && (request.cantidadPollos() != 0 || request.stockMinimoPollos() != 0))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Datos de apertura inválidos"
            );
        }
    }

    // VALIDAR SOLICITUD DE CIERRE

    private void validarSolicitudCierre(
            CierreCajaRequest request
    ) {

        if (request == null
                || request.operationKey() == null
                || request.efectivoContado() == null
                || request.efectivoContado().signum() < 0
                || request.yapeVerificado() == null
                || request.yapeVerificado().signum() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Datos de cierre inválidos"
            );
        }
    }

    // VALIDAR MONTOS RECIBIDOS

    private void validarMontoRemoto(BigDecimal monto) {

        if (monto == null || monto.signum() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Monto recibido de ventas inválido"
            );
        }
    }

    // VALIDAR TRABAJADOR

    private void validarTrabajador(
            Long usuarioId,
            String usuarioNombre
    ) {

        if (usuarioId == null
                || usuarioId <= 0
                || usuarioNombre == null
                || usuarioNombre.isBlank()
                || usuarioNombre.strip().length() > 100) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Trabajador no identificado"
            );
        }
    }

    private String normalizar(String valor) {

        return valor == null || valor.isBlank()
                ? null
                : valor.strip();
    }
}
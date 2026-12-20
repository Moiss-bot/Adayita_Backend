package com.adayita.ventas.service;

import com.adayita.ventas.dto.PagoResponse;
import com.adayita.ventas.dto.RegistrarPagoRequest;
import com.adayita.ventas.mapper.PagoMapper;

import com.adayita.ventas.model.EstadoVenta;
import com.adayita.ventas.model.JornadaVenta;
import com.adayita.ventas.model.MetodoPago;
import com.adayita.ventas.model.Pago;
import com.adayita.ventas.model.Venta;

import com.adayita.ventas.repository.PagoRepository;
import com.adayita.ventas.repository.VentaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class PagoService {

    private static final ZoneId ZONA_PERU =
            ZoneId.of("America/Lima");

    private final PagoRepository pagoRepository;
    private final VentaRepository ventaRepository;
    private final PagoMapper pagoMapper;
    private final EntityManager entityManager;
    private final JornadaAdmisionService jornadaAdmisionService;

    public PagoService(
            PagoRepository pagoRepository,
            VentaRepository ventaRepository,
            PagoMapper pagoMapper,
            EntityManager entityManager,
            JornadaAdmisionService jornadaAdmisionService
    ) {
        this.pagoRepository = pagoRepository;
        this.ventaRepository = ventaRepository;
        this.pagoMapper = pagoMapper;
        this.entityManager = entityManager;
        this.jornadaAdmisionService = jornadaAdmisionService;
    }

    // REGISTRAR PAGO O COBRANZA

    @Transactional
    public PagoResponse registrarPago(
            Long ventaId,
            RegistrarPagoRequest request,
            Long usuarioId,
            String usuarioNombre
    ) {

        validarSolicitud(
                ventaId,
                request,
                usuarioId,
                usuarioNombre
        );

        // BLOQUEAR CLAVE DE IDEMPOTENCIA

        bloquearOperationKey(
                request.operationKey()
        );

        // VERIFICAR SI EL PAGO YA EXISTE

        Pago existente = pagoRepository
                .findByOperationKey(
                        request.operationKey()
                )
                .orElse(null);

        if (existente != null) {

            validarPagoExistente(
                    existente,
                    ventaId,
                    request,
                    usuarioId
            );

            return pagoMapper.toResponse(existente);
        }

        // VERIFICAR QUE EXISTA UNA CAJA ABIERTA

        JornadaVenta jornada =
                jornadaAdmisionService.admitirNuevaOperacion();

        // BLOQUEAR VENTA PARA EVITAR COBROS SIMULTANEOS

        Venta venta = ventaRepository
                .findLockedById(ventaId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Venta no encontrada"
                        )
                );

        if (venta.getEstado()
                != EstadoVenta.CONFIRMADA) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Solo se pueden cobrar ventas confirmadas"
            );
        }

        // CALCULAR DEUDA ACTUAL

        BigDecimal totalPagado =
                pagoRepository.sumarPagosPorVenta(
                        ventaId
                );

        if (totalPagado == null) {
            totalPagado = BigDecimal.ZERO;
        }

        BigDecimal deuda =
                venta.getTotal().subtract(totalPagado);

        if (deuda.signum() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La venta ya se encuentra pagada"
            );
        }

        BigDecimal monto = request.monto()
                .setScale(
                        2,
                        RoundingMode.UNNECESSARY
                );

        if (monto.compareTo(deuda) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto supera la deuda pendiente de S/ "
                            + deuda.toPlainString()
            );
        }

        // REGISTRAR PAGO

        Pago pago = new Pago();

        pago.setOperationKey(
                request.operationKey()
        );

        pago.setVenta(venta);

        // ASOCIAR PAGO A LA CAJA ACTUAL

        pago.setCajaId(
                jornada.getCajaId()
        );

        pago.setMonto(monto);

        pago.setMetodoPago(
                request.metodoPago()
        );

        pago.setUsuarioId(usuarioId);

        pago.setUsuarioNombre(
                usuarioNombre.strip()
        );

        pago.setObservacion(
                normalizarTexto(
                        request.observacion()
                )
        );

        Pago guardado =
                pagoRepository.saveAndFlush(pago);

        return pagoMapper.toResponse(guardado);
    }

    // VALIDAR PAGO EXISTENTE

    private void validarPagoExistente(
            Pago pago,
            Long ventaId,
            RegistrarPagoRequest request,
            Long usuarioId
    ) {

        if (!Objects.equals(
                pago.getUsuarioId(),
                usuarioId
        )) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El pago pertenece a otro trabajador"
            );
        }

        boolean coincide =
                Objects.equals(
                        pago.getVenta().getId(),
                        ventaId
                )
                        && pago.getMonto().compareTo(
                        request.monto()
                ) == 0
                        && pago.getMetodoPago()
                        == request.metodoPago()
                        && Objects.equals(
                        normalizarTexto(
                                pago.getObservacion()
                        ),
                        normalizarTexto(
                                request.observacion()
                        )
                );

        if (!coincide) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La clave corresponde a un pago diferente"
            );
        }
    }

    // BLOQUEO DE IDEMPOTENCIA EN POSTGRESQL

    private void bloquearOperationKey(
            UUID operationKey
    ) {

        long clave =
                operationKey.getMostSignificantBits()
                        ^ operationKey.getLeastSignificantBits();

        entityManager.createNativeQuery(
                        "SELECT 1 FROM pg_advisory_xact_lock(:clave)"
                )
                .setParameter("clave", clave)
                .getSingleResult();
    }

    // LISTAR PAGOS DE UNA VENTA

    @Transactional(readOnly = true)
    public List<PagoResponse> listarPorVenta(
            Long ventaId
    ) {

        if (!ventaRepository.existsById(ventaId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Venta no encontrada"
            );
        }

        return pagoMapper.toResponseList(
                pagoRepository
                        .findByVenta_IdOrderByFechaPagoAscIdAsc(
                                ventaId
                        )
        );
    }

    // LISTAR PAGOS POR TRABAJADOR

    @Transactional(readOnly = true)
    public List<PagoResponse> listarPorUsuario(
            Long usuarioId
    ) {

        return pagoMapper.toResponseList(
                pagoRepository
                        .findByUsuarioIdOrderByFechaPagoDescIdDesc(
                                usuarioId
                        )
        );
    }

    // LISTAR PAGOS POR CLIENTE

    @Transactional(readOnly = true)
    public List<PagoResponse> listarPorCliente(
            Long clienteId
    ) {

        return pagoMapper.toResponseList(
                pagoRepository
                        .findByVenta_ClienteIdOrderByFechaPagoDescIdDesc(
                                clienteId
                        )
        );
    }

    // LISTAR COBRANZAS POR FECHAS

    @Transactional(readOnly = true)
    public List<PagoResponse> listarPorFechas(
            LocalDate desde,
            LocalDate hasta,
            MetodoPago metodoPago
    ) {

        validarFechas(desde, hasta);

        Instant inicio = desde
                .atStartOfDay(ZONA_PERU)
                .toInstant();

        Instant fin = hasta
                .plusDays(1)
                .atStartOfDay(ZONA_PERU)
                .toInstant();

        List<Pago> pagos =
                pagoRepository
                        .findByFechaPagoGreaterThanEqualAndFechaPagoLessThanOrderByFechaPagoDescIdDesc(
                                inicio,
                                fin
                        );

        return pagos.stream()
                .filter(pago ->
                        metodoPago == null
                                || pago.getMetodoPago()
                                == metodoPago
                )
                .map(pagoMapper::toResponse)
                .toList();
    }

    // CONSULTAR TOTAL PAGADO DE UNA VENTA

    @Transactional(readOnly = true)
    public BigDecimal obtenerTotalPagado(
            Long ventaId
    ) {

        if (!ventaRepository.existsById(ventaId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Venta no encontrada"
            );
        }

        BigDecimal total =
                pagoRepository.sumarPagosPorVenta(
                        ventaId
                );

        return total == null
                ? BigDecimal.ZERO.setScale(2)
                : total;
    }

    // CONSULTAR DEUDA ACTUAL

    @Transactional(readOnly = true)
    public BigDecimal obtenerDeuda(
            Long ventaId
    ) {

        Venta venta = ventaRepository
                .findById(ventaId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Venta no encontrada"
                        )
                );

        if (venta.getEstado()
                != EstadoVenta.CONFIRMADA) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La venta no se encuentra confirmada"
            );
        }

        BigDecimal totalPagado =
                pagoRepository.sumarPagosPorVenta(
                        ventaId
                );

        if (totalPagado == null) {
            totalPagado = BigDecimal.ZERO;
        }

        return venta.getTotal()
                .subtract(totalPagado);
    }

    // TOTAL COBRADO POR METODO Y FECHAS

    @Transactional(readOnly = true)
    public BigDecimal obtenerTotalPorMetodo(
            MetodoPago metodoPago,
            LocalDate desde,
            LocalDate hasta
    ) {

        validarFechas(desde, hasta);

        if (metodoPago == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar el método de pago"
            );
        }

        Instant inicio = desde
                .atStartOfDay(ZONA_PERU)
                .toInstant();

        Instant fin = hasta
                .plusDays(1)
                .atStartOfDay(ZONA_PERU)
                .toInstant();

        BigDecimal total =
                pagoRepository.sumarPagosPorMetodoYFecha(
                        metodoPago,
                        inicio,
                        fin
                );

        return total == null
                ? BigDecimal.ZERO.setScale(2)
                : total;
    }

    // VALIDAR SOLICITUD DE PAGO

    private void validarSolicitud(
            Long ventaId,
            RegistrarPagoRequest request,
            Long usuarioId,
            String usuarioNombre
    ) {

        if (ventaId == null || ventaId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identificador de venta inválido"
            );
        }

        if (usuarioId == null
                || usuarioId <= 0
                || usuarioNombre == null
                || usuarioNombre.isBlank()
                || usuarioNombre.strip().length() > 50) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado"
            );
        }

        if (request == null
                || request.operationKey() == null
                || request.monto() == null
                || request.monto().signum() <= 0
                || request.monto().scale() > 2
                || request.metodoPago() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Datos de pago inválidos"
            );
        }

        BigDecimal monto = request.monto()
                .setScale(
                        2,
                        RoundingMode.UNNECESSARY
                );

        if (monto.precision() > 14) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto supera el límite permitido"
            );
        }

        if (request.observacion() != null
                && request.observacion().length() > 250) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La observación supera los 250 caracteres"
            );
        }
    }

    // VALIDAR FECHAS

    private void validarFechas(
            LocalDate desde,
            LocalDate hasta
    ) {

        if (desde == null
                || hasta == null
                || desde.isAfter(hasta)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rango de fechas inválido"
            );
        }
    }

    // NORMALIZAR OBSERVACION

    private String normalizarTexto(
            String texto
    ) {

        return texto == null || texto.isBlank()
                ? null
                : texto.strip();
    }
}
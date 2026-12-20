package com.adayita.ventas.service;

import com.adayita.ventas.model.EstadoJornadaVenta;
import com.adayita.ventas.model.EstadoVenta;
import com.adayita.ventas.model.EstadoVentaOperacion;
import com.adayita.ventas.model.JornadaVenta;
import com.adayita.ventas.model.Pago;
import com.adayita.ventas.model.Venta;
import com.adayita.ventas.model.VentaOperacion;

import com.adayita.ventas.repository.JornadaVentaRepository;
import com.adayita.ventas.repository.PagoRepository;
import com.adayita.ventas.repository.VentaRepository;
import com.adayita.ventas.repository.VentaOperacionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class VentaPersistenciaService {

    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;
    private final VentaOperacionRepository operacionRepository;
    private final VentaOperacionService operacionService;
    private final JornadaVentaRepository jornadaRepository;

    public VentaPersistenciaService(
            VentaRepository ventaRepository,
            PagoRepository pagoRepository,
            VentaOperacionRepository operacionRepository,
            VentaOperacionService operacionService,
            JornadaVentaRepository jornadaRepository
    ) {
        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
        this.operacionRepository = operacionRepository;
        this.operacionService = operacionService;
        this.jornadaRepository = jornadaRepository;
    }

    // GUARDAR VENTA INICIAL

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Venta guardarVenta(
            Venta venta,
            UUID operationKey
    ) {

        VentaOperacion operacion =
                bloquearOperacion(operationKey);

        // EVITAR DUPLICAR VENTAS

        if (operacion.getVentaId() != null) {

            return ventaRepository
                    .findOneById(operacion.getVentaId())
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.CONFLICT,
                                    "La venta vinculada no existe"
                            )
                    );
        }

        if (operacion.getEstado()
                != EstadoVentaOperacion.EN_PROCESO) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La operación no se encuentra en proceso"
            );
        }

        if (!Objects.equals(
                venta.getUsuarioId(),
                operacion.getUsuarioId()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no corresponde a la operación"
            );
        }

        if (venta.getDetalles() == null
                || venta.getDetalles().isEmpty()
                || venta.getTotal() == null
                || venta.getTotal().signum() <= 0
                || venta.getTotalCuartos() == null
                || venta.getTotalCuartos() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos de la venta son inválidos"
            );
        }

        // VALIDAR JORNADA Y CAJA

        JornadaVenta jornada =
                validarJornada(operacion, venta);

        // ASOCIAR VENTA CON LA CAJA

        venta.setCajaId(jornada.getCajaId());

        venta.setOperationKey(operationKey);

        venta.setEstado(
                EstadoVenta.EN_PROCESO
        );

        Venta guardada =
                ventaRepository.saveAndFlush(venta);

        operacionService.vincularVenta(
                operationKey,
                guardada.getId()
        );

        return guardada;
    }

    // CONFIRMAR VENTA Y PAGOS INICIALES

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Venta confirmarVenta(
            UUID operationKey,
            Long ventaId,
            List<Pago> pagosIniciales
    ) {

        VentaOperacion operacion =
                bloquearOperacion(operationKey);

        if (!Objects.equals(
                operacion.getVentaId(),
                ventaId
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La venta no corresponde a la operación"
            );
        }

        Venta venta = bloquearVenta(ventaId);

        // LA OPERACION YA FUE COMPLETADA

        if (venta.getEstado() == EstadoVenta.CONFIRMADA
                && operacion.getEstado()
                == EstadoVentaOperacion.COMPLETADA) {

            return venta;
        }

        if (venta.getEstado() != EstadoVenta.EN_PROCESO
                || operacion.getEstado()
                != EstadoVentaOperacion.EN_PROCESO) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La venta no se encuentra en proceso"
            );
        }

        if (!operacion.isInventarioConfirmado()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El inventario todavía no está confirmado"
            );
        }

        // VERIFICAR QUE LA CAJA CORRESPONDA A LA OPERACION

        if (venta.getCajaId() == null
                || !Objects.equals(
                venta.getCajaId(),
                operacion.getCajaId()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La venta no corresponde a la caja de la operación"
            );
        }

        validarJornada(operacion, venta);

        List<Pago> pagos = pagosIniciales == null
                ? List.of()
                : pagosIniciales;

        BigDecimal totalPagado =
                validarPagosIniciales(venta, pagos);

        BigDecimal deuda =
                venta.getTotal().subtract(totalPagado);

        // LAS VENTAS CON DEUDA REQUIEREN CLIENTE

        if (deuda.signum() > 0
                && venta.getClienteId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe seleccionar un cliente para registrar una deuda"
            );
        }

        // REGISTRAR PAGOS INICIALES EN LA MISMA CAJA

        for (Pago pago : pagos) {

            pago.setVenta(venta);

            pago.setCajaId(
                    venta.getCajaId()
            );

            pago.setUsuarioId(
                    venta.getUsuarioId()
            );

            pago.setUsuarioNombre(
                    venta.getUsuarioNombre()
            );

            pagoRepository.save(pago);
        }

        pagoRepository.flush();

        // CONFIRMAR VENTA

        venta.setEstado(
                EstadoVenta.CONFIRMADA
        );

        venta.setFechaConfirmacion(
                Instant.now()
        );

        Venta confirmada =
                ventaRepository.saveAndFlush(venta);

        // COMPLETAR OPERACION IDEMPOTENTE

        operacionService.completar(
                operationKey,
                ventaId
        );

        return confirmada;
    }

    // VALIDAR JORNADA DE VENTAS

    private JornadaVenta validarJornada(
            VentaOperacion operacion,
            Venta venta
    ) {

        if (operacion.getCajaId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La operación no tiene una caja asignada"
            );
        }

        JornadaVenta jornada = jornadaRepository
                .findById(operacion.getCajaId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Jornada de ventas no encontrada"
                        )
                );

        // PERMITIR FINALIZAR OPERACIONES YA RESERVADAS

        if (jornada.getEstado() != EstadoJornadaVenta.ABIERTA
                && jornada.getEstado()
                != EstadoJornadaVenta.CIERRE_EN_PROCESO) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La jornada de ventas está cerrada"
            );
        }

        // VERIFICAR INVENTARIO DE LA JORNADA

        if (!Objects.equals(
                jornada.getInventarioId(),
                venta.getInventarioId()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El inventario no corresponde a la caja"
            );
        }

        return jornada;
    }

    // VALIDAR PAGOS INICIALES

    private BigDecimal validarPagosIniciales(
            Venta venta,
            List<Pago> pagos
    ) {

        BigDecimal totalPagado = BigDecimal.ZERO;

        Set<UUID> claves = new HashSet<>();

        for (Pago pago : pagos) {

            if (pago == null
                    || pago.getOperationKey() == null
                    || pago.getMonto() == null
                    || pago.getMonto().signum() <= 0
                    || pago.getMetodoPago() == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Los datos del pago son inválidos"
                );
            }

            if (!claves.add(pago.getOperationKey())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Existen claves de pago repetidas"
                );
            }

            if (pagoRepository.existsByOperationKey(
                    pago.getOperationKey()
            )) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La clave de pago ya fue utilizada"
                );
            }

            totalPagado = totalPagado.add(
                    pago.getMonto()
            );
        }

        if (totalPagado.compareTo(
                venta.getTotal()
        ) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto pagado supera el total de la venta"
            );
        }

        return totalPagado;
    }

    // MARCAR VENTA PARA REVISION

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void marcarRevision(
            UUID operationKey
    ) {

        VentaOperacion operacion =
                bloquearOperacion(operationKey);

        if (operacion.getEstado()
                != EstadoVentaOperacion.REQUIERE_REVISION) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La operación no está marcada para revisión"
            );
        }

        if (operacion.getVentaId() == null) {
            return;
        }

        Venta venta = bloquearVenta(
                operacion.getVentaId()
        );

        if (venta.getEstado() == EstadoVenta.EN_PROCESO) {

            venta.setEstado(
                    EstadoVenta.REQUIERE_REVISION
            );

            ventaRepository.saveAndFlush(venta);
        }
    }

    // BUSCAR VENTA POR CLAVE DE OPERACION

    @Transactional(readOnly = true)
    public Optional<Venta> buscarPorOperationKey(
            UUID operationKey
    ) {

        if (operationKey == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Clave de operación obligatoria"
            );
        }

        return ventaRepository.findByOperationKey(
                operationKey
        );
    }

    // BUSCAR VENTA POR ID

    @Transactional(readOnly = true)
    public Venta obtenerVenta(Long ventaId) {

        return ventaRepository
                .findOneById(ventaId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Venta no encontrada"
                        )
                );
    }

    // BLOQUEAR VENTA

    private Venta bloquearVenta(Long ventaId) {

        return ventaRepository
                .findLockedById(ventaId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Venta no encontrada"
                        )
                );
    }

    // BLOQUEAR OPERACION

    private VentaOperacion bloquearOperacion(
            UUID operationKey
    ) {

        return operacionRepository
                .findLockedByOperationKey(operationKey)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Operación no encontrada"
                        )
                );
    }
}
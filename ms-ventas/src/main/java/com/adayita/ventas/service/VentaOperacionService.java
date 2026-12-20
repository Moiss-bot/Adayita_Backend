package com.adayita.ventas.service;

import com.adayita.ventas.model.EstadoVentaOperacion;
import com.adayita.ventas.model.VentaOperacion;
import com.adayita.ventas.repository.VentaOperacionRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.UUID;

@Service
public class VentaOperacionService {

    private final VentaOperacionRepository repository;
    private final VentaOperacionInsercionService insercionService;

    public VentaOperacionService(
            VentaOperacionRepository repository,
            VentaOperacionInsercionService insercionService
    ) {
        this.repository = repository;
        this.insercionService = insercionService;
    }

    // RESERVAR OPERACION DE VENTA

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ResultadoReservaVenta reservarConResultado(
            UUID operationKey,
            String requestHash,
            Long usuarioId
    ) {

        validarDatos(operationKey, requestHash, usuarioId);

        VentaOperacion existente = repository
                .findByOperationKey(operationKey)
                .orElse(null);

        if (existente != null) {

            return new ResultadoReservaVenta(
                    validarOperacion(
                            existente,
                            requestHash,
                            usuarioId
                    ),
                    false
            );
        }

        try {

            VentaOperacion creada = insercionService.insertar(
                    operationKey,
                    requestHash,
                    usuarioId
            );

            return new ResultadoReservaVenta(creada, true);

        } catch (DataIntegrityViolationException ex) {

            VentaOperacion ganadora = repository
                    .findByOperationKey(operationKey)
                    .orElseThrow(() -> ex);

            return new ResultadoReservaVenta(
                    validarOperacion(
                            ganadora,
                            requestHash,
                            usuarioId
                    ),
                    false
            );
        }
    }

    // VALIDAR DATOS DE LA SOLICITUD

    private void validarDatos(
            UUID operationKey,
            String requestHash,
            Long usuarioId
    ) {

        if (operationKey == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Clave de operación obligatoria"
            );
        }

        if (requestHash == null
                || !requestHash.matches("[0-9a-f]{64}")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Huella de solicitud inválida"
            );
        }

        if (usuarioId == null || usuarioId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no identificado"
            );
        }
    }

    // VALIDAR OPERACION EXISTENTE

    private VentaOperacion validarOperacion(
            VentaOperacion operacion,
            String requestHash,
            Long usuarioId
    ) {

        if (!Objects.equals(
                operacion.getUsuarioId(),
                usuarioId
        )) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La operación pertenece a otro usuario"
            );
        }

        if (!requestHash.equals(
                operacion.getRequestHash()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La clave corresponde a una solicitud diferente"
            );
        }

        return operacion;
    }

    // CONSULTAR OPERACION

    @Transactional(readOnly = true)
    public VentaOperacion obtenerOperacion(
            UUID operationKey,
            Long usuarioId
    ) {

        VentaOperacion operacion = repository
                .findByOperationKey(operationKey)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Operación no encontrada"
                        )
                );

        if (!Objects.equals(
                operacion.getUsuarioId(),
                usuarioId
        )) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La operación pertenece a otro usuario"
            );
        }

        return operacion;
    }

    // VINCULAR VENTA CON LA OPERACION

    @Transactional(propagation = Propagation.MANDATORY)
    public void vincularVenta(
            UUID operationKey,
            Long ventaId
    ) {

        validarVentaId(ventaId);

        VentaOperacion operacion =
                obtenerOperacionBloqueada(operationKey);

        if (operacion.getVentaId() != null) {

            if (!Objects.equals(
                    operacion.getVentaId(),
                    ventaId
            )) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La operación ya tiene otra venta vinculada"
                );
            }

            return;
        }

        exigirEnProceso(operacion);

        operacion.setVentaId(ventaId);

        repository.saveAndFlush(operacion);
    }

    // CONFIRMAR DESCUENTO DE INVENTARIO

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void confirmarInventario(
            UUID operationKey
    ) {

        VentaOperacion operacion =
                obtenerOperacionBloqueada(operationKey);

        if (operacion.isInventarioConfirmado()) {
            return;
        }

        exigirEnProceso(operacion);

        if (operacion.getVentaId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La operación no tiene una venta vinculada"
            );
        }

        operacion.setInventarioConfirmado(true);

        repository.saveAndFlush(operacion);
    }

    // COMPLETAR OPERACION

    @Transactional(propagation = Propagation.MANDATORY)
    public void completar(
            UUID operationKey,
            Long ventaId
    ) {

        validarVentaId(ventaId);

        VentaOperacion operacion =
                obtenerOperacionBloqueada(operationKey);

        if (!Objects.equals(
                operacion.getVentaId(),
                ventaId
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La venta no corresponde a la operación"
            );
        }

        if (operacion.getEstado()
                == EstadoVentaOperacion.COMPLETADA) {

            return;
        }

        exigirEnProceso(operacion);

        if (!operacion.isInventarioConfirmado()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El inventario todavía no está confirmado"
            );
        }

        operacion.setEstado(
                EstadoVentaOperacion.COMPLETADA
        );

        operacion.setMensajeError(null);

        repository.saveAndFlush(operacion);
    }

    // MARCAR OPERACION PARA REVISION

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void marcarRevision(
            UUID operationKey,
            String mensaje
    ) {

        VentaOperacion operacion =
                obtenerOperacionBloqueada(operationKey);

        if (operacion.getEstado()
                == EstadoVentaOperacion.COMPLETADA
                || operacion.getEstado()
                == EstadoVentaOperacion.FALLIDA) {

            return;
        }

        operacion.setEstado(
                EstadoVentaOperacion.REQUIERE_REVISION
        );

        operacion.setMensajeError(
                normalizarMensaje(mensaje)
        );

        repository.saveAndFlush(operacion);
    }

    // MARCAR FALLO DEFINITIVO

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void marcarFallida(
            UUID operationKey,
            String mensaje
    ) {

        VentaOperacion operacion =
                obtenerOperacionBloqueada(operationKey);

        if (operacion.getEstado()
                == EstadoVentaOperacion.FALLIDA) {

            return;
        }

        exigirEnProceso(operacion);

        if (operacion.isInventarioConfirmado()
                || operacion.getVentaId() != null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La operación requiere revisión antes de cerrarse"
            );
        }

        operacion.setEstado(
                EstadoVentaOperacion.FALLIDA
        );

        operacion.setMensajeError(
                normalizarMensaje(mensaje)
        );

        repository.saveAndFlush(operacion);
    }

    // BLOQUEAR OPERACION EN BASE DE DATOS

    private VentaOperacion obtenerOperacionBloqueada(
            UUID operationKey
    ) {

        return repository
                .findLockedByOperationKey(operationKey)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Operación de venta no encontrada"
                        )
                );
    }

    // VALIDAR ESTADO DE LA OPERACION

    private void exigirEnProceso(
            VentaOperacion operacion
    ) {

        if (operacion.getEstado()
                != EstadoVentaOperacion.EN_PROCESO) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La operación no se encuentra en proceso"
            );
        }
    }

    private void validarVentaId(Long ventaId) {

        if (ventaId == null || ventaId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identificador de venta inválido"
            );
        }
    }

    // NORMALIZAR MENSAJE DE ERROR

    private String normalizarMensaje(String mensaje) {

        if (mensaje == null || mensaje.isBlank()) {

            return "Error durante el procesamiento de la operación";
        }

        String texto = mensaje.strip();

        return texto.length() > 500
                ? texto.substring(0, 500)
                : texto;
    }
}
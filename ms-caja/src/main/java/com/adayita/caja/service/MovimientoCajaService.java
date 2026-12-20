package com.adayita.caja.service;

import com.adayita.caja.dto.MovimientoCajaRequest;
import com.adayita.caja.dto.MovimientoCajaResponse;
import com.adayita.caja.mapper.MovimientoCajaMapper;
import com.adayita.caja.model.Caja;
import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.MovimientoCaja;
import com.adayita.caja.model.PeruTime;
import com.adayita.caja.model.TipoMovimientoCaja;
import com.adayita.caja.repository.CajaRepository;
import com.adayita.caja.repository.MovimientoCajaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class MovimientoCajaService {

    private final MovimientoCajaRepository movimientoRepository;

    private final CajaRepository cajaRepository;

    private final MovimientoCajaMapper mapper;

    public MovimientoCajaService(
            MovimientoCajaRepository movimientoRepository,
            CajaRepository cajaRepository,
            MovimientoCajaMapper mapper
    ) {

        this.movimientoRepository = movimientoRepository;
        this.cajaRepository = cajaRepository;
        this.mapper = mapper;
    }

    // REGISTRAR MOVIMIENTO

    @Transactional
    public MovimientoCajaResponse registrarMovimiento(
            Long cajaId,
            MovimientoCajaRequest request,
            Long usuarioId,
            String usuarioNombre
    ) {

        validarTrabajador(usuarioId, usuarioNombre);

        validarSolicitud(request);

        Caja caja = cajaRepository.findOneById(cajaId)

                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Caja no encontrada"
                        )
                );

        String motivo = request.motivo().strip();

        // Verificar idempotencia

        var existente =
                movimientoRepository.findByOperationKey(
                        request.operationKey()
                );

        if (existente.isPresent()) {

            MovimientoCaja movimiento = existente.get();

            boolean mismosDatos =

                    Objects.equals(
                            movimiento.getCaja().getId(),
                            cajaId
                    )

                            && Objects.equals(
                            movimiento.getUsuarioId(),
                            usuarioId
                    )

                            && movimiento.getTipo() == request.tipo()

                            && movimiento.getMonto()
                            .compareTo(request.monto()) == 0

                            && Objects.equals(
                            movimiento.getMotivo(),
                            motivo
                    );

            if (!mismosDatos) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La clave pertenece a otro movimiento"
                );
            }

            return mapper.toResponse(movimiento);
        }

        // Validar estado de caja

        if (caja.getEstado() != EstadoCaja.ABIERTA) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La caja no se encuentra abierta"
            );
        }

        if (!caja.getFecha().equals(PeruTime.hoy())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La caja pertenece a una jornada anterior"
            );
        }

        // Registrar nuevo movimiento

        MovimientoCaja movimiento = new MovimientoCaja();

        movimiento.setCaja(caja);

        movimiento.setOperationKey(
                request.operationKey()
        );

        movimiento.setTipo(
                request.tipo()
        );

        movimiento.setMonto(
                request.monto()
        );

        movimiento.setMotivo(motivo);

        movimiento.setUsuarioId(usuarioId);

        movimiento.setUsuarioNombre(
                usuarioNombre.strip()
        );

        MovimientoCaja guardado =
                movimientoRepository.saveAndFlush(movimiento);

        return mapper.toResponse(guardado);
    }

    // LISTAR MOVIMIENTOS DE UNA CAJA

    @Transactional(readOnly = true)
    public List<MovimientoCajaResponse> listarPorCaja(
            Long cajaId
    ) {

        validarCaja(cajaId);

        return mapper.toResponseList(

                movimientoRepository
                        .findByCaja_IdOrderByFechaHoraAscIdAsc(
                                cajaId
                        )
        );
    }

    // LISTAR MOVIMIENTOS POR TIPO

    @Transactional(readOnly = true)
    public List<MovimientoCajaResponse> listarPorTipo(
            Long cajaId,
            TipoMovimientoCaja tipo
    ) {

        validarCaja(cajaId);

        if (tipo == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El tipo de movimiento es obligatorio"
            );
        }

        return mapper.toResponseList(

                movimientoRepository
                        .findByCaja_IdAndTipoOrderByFechaHoraAscIdAsc(
                                cajaId,
                                tipo
                        )
        );
    }

    // LISTAR MOVIMIENTOS POR TRABAJADOR

    @Transactional(readOnly = true)
    public List<MovimientoCajaResponse> listarPorUsuario(
            Long cajaId,
            Long usuarioId
    ) {

        validarCaja(cajaId);

        if (usuarioId == null || usuarioId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identificador de trabajador inválido"
            );
        }

        return mapper.toResponseList(

                movimientoRepository
                        .findByCaja_IdAndUsuarioIdOrderByFechaHoraDescIdDesc(
                                cajaId,
                                usuarioId
                        )
        );
    }

    // VALIDAR EXISTENCIA DE CAJA

    private void validarCaja(Long cajaId) {

        if (cajaId == null || cajaId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identificador de caja inválido"
            );
        }

        if (!cajaRepository.existsById(cajaId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Caja no encontrada"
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

    // VALIDAR SOLICITUD

    private void validarSolicitud(
            MovimientoCajaRequest request
    ) {

        if (request == null

                || request.operationKey() == null

                || request.tipo() == null

                || request.monto() == null

                || request.monto().signum() <= 0

                || request.motivo() == null

                || request.motivo().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos del movimiento son inválidos"
            );
        }
    }
}
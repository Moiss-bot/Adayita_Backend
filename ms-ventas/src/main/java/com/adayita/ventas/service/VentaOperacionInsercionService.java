package com.adayita.ventas.service;

import com.adayita.ventas.model.EstadoVentaOperacion;
import com.adayita.ventas.model.JornadaVenta;
import com.adayita.ventas.model.VentaOperacion;
import com.adayita.ventas.repository.VentaOperacionRepository;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class VentaOperacionInsercionService {

    private final VentaOperacionRepository repository;
    private final JornadaAdmisionService jornadaAdmisionService;

    public VentaOperacionInsercionService(
            VentaOperacionRepository repository,
            JornadaAdmisionService jornadaAdmisionService
    ) {
        this.repository = repository;
        this.jornadaAdmisionService = jornadaAdmisionService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public VentaOperacion insertar(
            UUID operationKey,
            String requestHash,
            Long usuarioId
    ) {

        // VERIFICAR QUE EXISTA UNA JORNADA ABIERTA

        JornadaVenta jornada =
                jornadaAdmisionService.admitirNuevaOperacion();

        if (jornada.getInventarioId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La caja activa es exclusiva de cobranzas. No admite nuevos pedidos.");
        }

        // RESERVAR OPERACION DE VENTA

        VentaOperacion operacion = new VentaOperacion();

        operacion.setOperationKey(operationKey);

        operacion.setRequestHash(requestHash);

        operacion.setUsuarioId(usuarioId);

        operacion.setCajaId(jornada.getCajaId());

        operacion.setEstado(
                EstadoVentaOperacion.EN_PROCESO
        );

        operacion.setInventarioOperationKey(
                UUID.randomUUID()
        );

        operacion.setInventarioConfirmado(false);

        return repository.saveAndFlush(operacion);
    }
}
package com.adayita.ventas.service;

import com.adayita.ventas.model.EstadoJornadaVenta;
import com.adayita.ventas.model.JornadaVenta;
import com.adayita.ventas.model.PeruTime;
import com.adayita.ventas.repository.JornadaVentaRepository;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class JornadaAdmisionService {

    private static final long LOCK_JORNADA =
            0x414441594A4F524EL;

    private final JornadaVentaRepository repository;

    private final EntityManager entityManager;

    public JornadaAdmisionService(
            JornadaVentaRepository repository,
            EntityManager entityManager
    ) {

        this.repository = repository;
        this.entityManager = entityManager;
    }

    // VALIDAR ADMISION DE NUEVAS OPERACIONES

    @Transactional(propagation = Propagation.MANDATORY)
    public JornadaVenta admitirNuevaOperacion() {

        bloquearJornada();

        List<JornadaVenta> activas =
                repository.findAllByEstadoIn(

                        List.of(
                                EstadoJornadaVenta.ABIERTA,
                                EstadoJornadaVenta.CIERRE_EN_PROCESO
                        )
                );

        if (activas.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Debe abrir caja antes de registrar operaciones"
            );
        }

        if (activas.size() != 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Existe más de una jornada activa"
            );
        }

        JornadaVenta jornada = activas.getFirst();

        if (jornada.getEstado() != EstadoJornadaVenta.ABIERTA) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La caja se encuentra en proceso de cierre"
            );
        }

        if (!jornada.getFecha().equals(PeruTime.hoy())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Debe regularizar la jornada anterior"
            );
        }

        return jornada;
    }

    // BLOQUEO TRANSACCIONAL DE JORNADA

    @Transactional(propagation = Propagation.MANDATORY)
    public void bloquearJornada() {

        entityManager.createNativeQuery(
                        "SELECT 1 FROM pg_advisory_xact_lock(:clave)"
                )

                .setParameter("clave", LOCK_JORNADA)

                .getSingleResult();
    }
}
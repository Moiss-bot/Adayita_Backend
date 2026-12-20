package com.adayita.ventas.repository;

import com.adayita.ventas.model.EstadoJornadaVenta;
import com.adayita.ventas.model.JornadaVenta;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JornadaVentaRepository
        extends JpaRepository<JornadaVenta, Long> {

    @org.springframework.data.jpa.repository.Query(value = "SELECT EXISTS (SELECT 1 FROM jornada_reaperturas WHERE cierre_operation_key = :clave)", nativeQuery = true)
    boolean cierreArchivado(@org.springframework.data.repository.query.Param("clave") UUID clave);


    boolean existsByFechaAndInventarioIdIsNotNull(LocalDate fecha);

    Optional<JornadaVenta> findByAperturaOperationKey(
            UUID aperturaOperationKey
    );

    Optional<JornadaVenta> findByCierreOperationKey(
            UUID cierreOperationKey
    );

    List<JornadaVenta> findAllByEstadoIn(
            Collection<EstadoJornadaVenta> estados
    );
}
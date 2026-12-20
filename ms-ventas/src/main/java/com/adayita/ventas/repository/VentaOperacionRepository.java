package com.adayita.ventas.repository;

import com.adayita.ventas.model.EstadoVentaOperacion;
import com.adayita.ventas.model.VentaOperacion;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VentaOperacionRepository
        extends JpaRepository<VentaOperacion, Long> {

    Optional<VentaOperacion> findByOperationKey(
            UUID operationKey
    );

    boolean existsByOperationKey(
            UUID operationKey
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<VentaOperacion> findLockedByOperationKey(
            UUID operationKey
    );

    Optional<VentaOperacion> findByInventarioOperationKey(
            UUID inventarioOperationKey
    );

    List<VentaOperacion> findByVentaId(
            Long ventaId
    );

    List<VentaOperacion>
    findByEstadoOrderByFechaCreacionAsc(
            EstadoVentaOperacion estado
    );

    List<VentaOperacion>
    findByEstadoAndFechaActualizacionBeforeOrderByFechaActualizacionAsc(
            EstadoVentaOperacion estado,
            Instant fecha
    );

    List<VentaOperacion>
    findByUsuarioIdOrderByFechaCreacionDesc(
            Long usuarioId
    );

    // OPERACIONES POR CAJA

    List<VentaOperacion>
    findByCajaIdOrderByFechaCreacionAsc(
            Long cajaId
    );

    List<VentaOperacion>
    findByCajaIdAndEstadoInOrderByFechaCreacionAsc(
            Long cajaId,
            Collection<EstadoVentaOperacion> estados
    );

    // CONTAR OPERACIONES PENDIENTES

    long countByCajaIdAndEstadoIn(
            Long cajaId,
            Collection<EstadoVentaOperacion> estados
    );

    boolean existsByCajaIdAndEstadoIn(
            Long cajaId,
            Collection<EstadoVentaOperacion> estados
    );

    // DETECTAR OPERACIONES ANTIGUAS SIN CAJA ASIGNADA

    long countByCajaIdIsNullAndEstadoIn(
            Collection<EstadoVentaOperacion> estados
    );
}
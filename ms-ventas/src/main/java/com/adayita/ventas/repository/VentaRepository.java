package com.adayita.ventas.repository;

import com.adayita.ventas.model.EstadoVenta;
import com.adayita.ventas.model.Venta;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VentaRepository extends
        JpaRepository<Venta, Long>,
        JpaSpecificationExecutor<Venta> {

    @EntityGraph(attributePaths = "detalles")
    List<Venta> findAllByOrderByFechaDescIdDesc();

    @EntityGraph(attributePaths = "detalles")
    Optional<Venta> findOneById(Long id);

    @EntityGraph(attributePaths = "detalles")
    Optional<Venta> findByOperationKey(UUID operationKey);

    boolean existsByOperationKey(UUID operationKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Venta> findLockedById(Long id);

    List<Venta> findByEstadoOrderByFechaDescIdDesc(
            EstadoVenta estado
    );

    List<Venta> findByClienteIdOrderByFechaDescIdDesc(
            Long clienteId
    );

    List<Venta> findByUsuarioIdOrderByFechaDescIdDesc(
            Long usuarioId
    );

    List<Venta> findByInventarioIdOrderByFechaDescIdDesc(
            Long inventarioId
    );

    List<Venta>
    findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaDescIdDesc(
            Instant desde,
            Instant hasta
    );

    List<Venta>
    findByEstadoAndFechaGreaterThanEqualAndFechaLessThanOrderByFechaDescIdDesc(
            EstadoVenta estado,
            Instant desde,
            Instant hasta
    );

    List<Venta> findByClienteIdAndEstadoOrderByFechaDescIdDesc(
            Long clienteId,
            EstadoVenta estado
    );

    boolean existsByInventarioIdAndEstado(
            Long inventarioId,
            EstadoVenta estado
    );

    // CONSULTAS POR CAJA

    List<Venta> findByCajaIdOrderByFechaDescIdDesc(
            Long cajaId
    );

    List<Venta> findByCajaIdAndEstado(
            Long cajaId,
            EstadoVenta estado
    );

    long countByCajaIdAndEstado(
            Long cajaId,
            EstadoVenta estado
    );
}
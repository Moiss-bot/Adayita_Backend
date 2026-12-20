package com.adayita.ventas.repository;

import com.adayita.ventas.model.MetodoPago;
import com.adayita.ventas.model.Pago;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PagoRepository
        extends JpaRepository<Pago, Long> {

    Optional<Pago> findByOperationKey(
            UUID operationKey
    );

    boolean existsByOperationKey(
            UUID operationKey
    );

    // PagoMapper utiliza el ID de la venta al construir la respuesta.
    @EntityGraph(attributePaths = "venta")
    List<Pago> findByVenta_IdOrderByFechaPagoAscIdAsc(
            Long ventaId
    );

    List<Pago> findByUsuarioIdOrderByFechaPagoDescIdDesc(
            Long usuarioId
    );

    List<Pago> findByMetodoPagoOrderByFechaPagoDescIdDesc(
            MetodoPago metodoPago
    );

    List<Pago>
    findByFechaPagoGreaterThanEqualAndFechaPagoLessThanOrderByFechaPagoDescIdDesc(
            Instant desde,
            Instant hasta
    );

    List<Pago>
    findByMetodoPagoAndFechaPagoGreaterThanEqualAndFechaPagoLessThan(
            MetodoPago metodoPago,
            Instant desde,
            Instant hasta
    );

    List<Pago>
    findByVenta_ClienteIdOrderByFechaPagoDescIdDesc(
            Long clienteId
    );

    @Query("""
            SELECT COALESCE(SUM(p.monto), 0)
            FROM Pago p
            WHERE p.venta.id = :ventaId
            """)
    BigDecimal sumarPagosPorVenta(
            @Param("ventaId") Long ventaId
    );

    @Query("""
            SELECT COALESCE(SUM(p.monto), 0)
            FROM Pago p
            WHERE p.venta.id = :ventaId
            AND p.metodoPago = :metodoPago
            """)
    BigDecimal sumarPagosPorVentaYMetodo(
            @Param("ventaId") Long ventaId,
            @Param("metodoPago") MetodoPago metodoPago
    );

    @Query("""
            SELECT COALESCE(SUM(p.monto), 0)
            FROM Pago p
            WHERE p.metodoPago = :metodoPago
            AND p.fechaPago >= :desde
            AND p.fechaPago < :hasta
            """)
    BigDecimal sumarPagosPorMetodoYFecha(
            @Param("metodoPago") MetodoPago metodoPago,
            @Param("desde") Instant desde,
            @Param("hasta") Instant hasta
    );

    // CONSULTAS POR CAJA

    List<Pago> findByCajaId(
            Long cajaId
    );

    List<Pago> findByCajaIdOrderByFechaPagoAscIdAsc(
            Long cajaId
    );

    List<Pago> findByCajaIdAndMetodoPago(
            Long cajaId,
            MetodoPago metodoPago
    );

    // TOTAL COBRADO EN UNA CAJA

    @Query("""
            SELECT COALESCE(SUM(p.monto), 0)
            FROM Pago p
            WHERE p.cajaId = :cajaId
            """)
    BigDecimal sumarPagosPorCaja(
            @Param("cajaId") Long cajaId
    );

    // TOTAL COBRADO EN EFECTIVO O YAPE POR CAJA

    @Query("""
            SELECT COALESCE(SUM(p.monto), 0)
            FROM Pago p
            WHERE p.cajaId = :cajaId
            AND p.metodoPago = :metodoPago
            """)
    BigDecimal sumarPagosPorCajaYMetodo(
            @Param("cajaId") Long cajaId,
            @Param("metodoPago") MetodoPago metodoPago
    );
}
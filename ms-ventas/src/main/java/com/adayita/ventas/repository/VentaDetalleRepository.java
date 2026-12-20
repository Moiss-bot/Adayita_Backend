package com.adayita.ventas.repository;

import com.adayita.ventas.model.EstadoVenta;
import com.adayita.ventas.model.VentaDetalle;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface VentaDetalleRepository
        extends JpaRepository<VentaDetalle, Long> {

    boolean existsByProductoId(Long productoId);

    List<VentaDetalle> findByVenta_IdOrderByIdAsc(
            Long ventaId
    );

    List<VentaDetalle> findByProductoIdOrderByIdDesc(
            Long productoId
    );

    List<VentaDetalle> findByProductoIdAndVenta_Estado(
            Long productoId,
            EstadoVenta estado
    );

    List<VentaDetalle>
    findByVenta_EstadoAndVenta_FechaGreaterThanEqualAndVenta_FechaLessThan(
            EstadoVenta estado,
            Instant desde,
            Instant hasta
    );
}
package com.adayita.ventas.repository;

import com.adayita.ventas.model.VentaDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VentaDetalleRepository extends JpaRepository<VentaDetalle, Long> {
    boolean existsByProductoId(Long productoId);
}
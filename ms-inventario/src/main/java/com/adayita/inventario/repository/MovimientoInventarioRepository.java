package com.adayita.inventario.repository;

import com.adayita.inventario.model.MovimientoInventario;
import com.adayita.inventario.model.TipoMovimiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MovimientoInventarioRepository
        extends JpaRepository<MovimientoInventario, Long> {

    Optional<MovimientoInventario> findByOperationKey(
            UUID operationKey
    );

    Optional<MovimientoInventario> findByOperacionOrigenKey(
            UUID operacionOrigenKey
    );

    boolean existsByOperationKey(UUID operationKey);

    boolean existsByOperacionOrigenKey(UUID operacionOrigenKey);

    List<MovimientoInventario>
    findByInventario_IdOrderByFechaHoraDescIdDesc(
            Long inventarioId
    );

    List<MovimientoInventario>
    findByVentaIdOrderByFechaHoraDescIdDesc(
            Long ventaId
    );

    List<MovimientoInventario>
    findByUsuarioIdOrderByFechaHoraDescIdDesc(
            Long usuarioId
    );

    List<MovimientoInventario>
    findByInventario_IdAndTipoOrderByFechaHoraDescIdDesc(
            Long inventarioId,
            TipoMovimiento tipo
    );

    List<MovimientoInventario>
    findByFechaHoraGreaterThanEqualAndFechaHoraLessThanOrderByFechaHoraDescIdDesc(
            Instant desde,
            Instant hasta
    );
}
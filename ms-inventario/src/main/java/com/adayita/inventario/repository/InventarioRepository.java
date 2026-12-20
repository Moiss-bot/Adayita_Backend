package com.adayita.inventario.repository;

import com.adayita.inventario.model.EstadoInventario;
import com.adayita.inventario.model.Inventario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InventarioRepository
        extends JpaRepository<Inventario, Long> {

    Optional<Inventario> findByFecha(LocalDate fecha);

    boolean existsByFecha(LocalDate fecha);

    List<Inventario> findAllByOrderByFechaDesc();

    List<Inventario> findByFechaBetweenOrderByFechaDesc(
            LocalDate desde,
            LocalDate hasta
    );

    List<Inventario> findByEstadoOrderByFechaDesc(
            EstadoInventario estado
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Inventario> findOneById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Inventario> findOneByFecha(LocalDate fecha);
}
package com.adayita.producto.repository;

import com.adayita.producto.model.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    List<Producto> findAllByActivoTrueOrderByNombreAsc();

    List<Producto> findAllByActivoFalseOrderByNombreAsc();

    Optional<Producto> findByIdAndActivoTrue(Long id);

    List<Producto> findByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(
            String nombre
    );

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Producto> findOneById(Long id);
}
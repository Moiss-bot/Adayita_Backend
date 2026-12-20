package com.adayita.cliente.repository;

import com.adayita.cliente.model.Cliente;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    List<Cliente> findAllByActivoTrueOrderByNombreAscApellidoAsc();

    List<Cliente> findAllByActivoFalseOrderByNombreAscApellidoAsc();

    Optional<Cliente> findByIdAndActivoTrue(Long id);

    List<Cliente>
    findByActivoTrueAndNombreContainingIgnoreCaseOrActivoTrueAndApellidoContainingIgnoreCaseOrActivoTrueAndTelefonoContainingOrderByNombreAscApellidoAsc(
            String nombre,
            String apellido,
            String telefono
    );

    List<Cliente>
    findByActivoTrueAndNombreIgnoreCaseAndApellidoIgnoreCase(
            String nombre,
            String apellido
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Cliente> findOneById(Long id);
}
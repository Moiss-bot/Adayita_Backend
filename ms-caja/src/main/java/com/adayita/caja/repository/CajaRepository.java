package com.adayita.caja.repository;

import com.adayita.caja.model.Caja;
import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.TipoCaja;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CajaRepository extends JpaRepository<Caja, Long> {
    @org.springframework.data.jpa.repository.Query(value = "SELECT EXISTS (SELECT 1 FROM caja_reaperturas WHERE cierre_operation_key = :clave)", nativeQuery = true)
    boolean cierreArchivado(@org.springframework.data.repository.query.Param("clave") UUID clave);


    Optional<Caja> findFirstByFechaOrderByIdDesc(LocalDate fecha);

    boolean existsByFechaAndTipo(LocalDate fecha, TipoCaja tipo);

    Optional<Caja> findByInventarioId(Long inventarioId);

    Optional<Caja> findByAperturaOperationKey(
            UUID aperturaOperationKey
    );

    Optional<Caja> findByCierreOperationKey(
            UUID cierreOperationKey
    );

    List<Caja> findAllByEstadoInOrderByFechaDescIdDesc(
            Collection<EstadoCaja> estados
    );

    List<Caja> findAllByOrderByFechaDescIdDesc();

    List<Caja> findAllByEstadoOrderByFechaDescIdDesc(
            EstadoCaja estado
    );

    List<Caja> findByFechaBetweenOrderByFechaDescIdDesc(
            LocalDate desde,
            LocalDate hasta
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Caja> findOneById(Long id);



}
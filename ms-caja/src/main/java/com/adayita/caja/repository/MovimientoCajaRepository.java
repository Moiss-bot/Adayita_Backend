package com.adayita.caja.repository;

import com.adayita.caja.model.MovimientoCaja;
import com.adayita.caja.model.TipoMovimientoCaja;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MovimientoCajaRepository
        extends JpaRepository<MovimientoCaja, Long> {

    Optional<MovimientoCaja> findByOperationKey(
            UUID operationKey
    );

    List<MovimientoCaja>
    findByCaja_IdOrderByFechaHoraAscIdAsc(
            Long cajaId
    );

    List<MovimientoCaja>
    findByCaja_IdAndTipoOrderByFechaHoraAscIdAsc(
            Long cajaId,
            TipoMovimientoCaja tipo
    );

    List<MovimientoCaja>
    findByCaja_IdAndUsuarioIdOrderByFechaHoraDescIdDesc(
            Long cajaId,
            Long usuarioId
    );

}
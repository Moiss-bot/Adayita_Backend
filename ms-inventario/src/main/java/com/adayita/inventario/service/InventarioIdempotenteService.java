package com.adayita.inventario.service;

import com.adayita.inventario.model.MovimientoInventario;
import com.adayita.inventario.model.TipoMovimiento;
import com.adayita.inventario.repository.MovimientoInventarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class InventarioIdempotenteService {

    private final MovimientoInventarioRepository repository;
    private final JdbcTemplate jdbcTemplate;

    public InventarioIdempotenteService(
            MovimientoInventarioRepository repository,
            JdbcTemplate jdbcTemplate
    ) {
        this.repository = repository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void bloquearOperaciones() {

        jdbcTemplate.execute(
                "SELECT pg_advisory_xact_lock(8083001)"
        );
    }

    public Optional<MovimientoInventario> buscarOperacion(
            UUID operationKey
    ) {
        return repository.findByOperationKey(operationKey);
    }

    public void validarOperacionExistente(
            MovimientoInventario movimiento,
            Long inventarioId,
            TipoMovimiento tipo,
            Integer cantidadCuartos,
            Long ventaId,
            UUID operacionOrigenKey,
            String motivo,
            Long usuarioId
    ) {

        boolean coincide =
                Objects.equals(
                        movimiento.getInventario().getId(),
                        inventarioId
                )
                        && movimiento.getTipo() == tipo
                        && Objects.equals(
                        movimiento.getCantidadCuartos(),
                        cantidadCuartos
                )
                        && Objects.equals(
                        movimiento.getVentaId(),
                        ventaId
                )
                        && Objects.equals(
                        movimiento.getOperacionOrigenKey(),
                        operacionOrigenKey
                )
                        && Objects.equals(
                        movimiento.getMotivo(),
                        motivo
                )
                        && Objects.equals(
                        movimiento.getUsuarioId(),
                        usuarioId
                );

        if (!coincide) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La clave de operación ya fue utilizada con otros datos"
            );
        }
    }

    public void validarReposicionUnica(
            UUID operacionOrigenKey
    ) {

        if (repository.existsByOperacionOrigenKey(
                operacionOrigenKey
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El stock de esta operación ya fue repuesto"
            );
        }
    }
}
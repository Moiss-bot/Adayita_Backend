package com.adayita.inventario.service;

import com.adayita.inventario.model.Inventario;
import com.adayita.inventario.model.MovimientoInventario;
import com.adayita.inventario.model.TipoMovimiento;
import com.adayita.inventario.repository.MovimientoInventarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventarioIdempotenteServiceTest {

    @Mock
    private MovimientoInventarioRepository movimientoRepository;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private InventarioIdempotenteService service;

    private MovimientoInventario movimiento;
    private UUID operationKey;

    @BeforeEach
    void setUp() {

        operationKey = UUID.randomUUID();

        Inventario inventario = new Inventario();
        inventario.setId(1L);

        movimiento = new MovimientoInventario();

        movimiento.setInventario(inventario);
        movimiento.setOperationKey(operationKey);
        movimiento.setTipo(TipoMovimiento.DESCUENTO_VENTA);
        movimiento.setCantidadCuartos(4);
        movimiento.setVentaId(101L);
        movimiento.setUsuarioId(2L);
        movimiento.setStockAnterior(40);
        movimiento.setStockNuevo(36);
    }

    @Test
    void debeEncontrarOperacionExistente() {

        when(movimientoRepository.findByOperationKey(operationKey))
                .thenReturn(Optional.of(movimiento));

        assertEquals(
                Optional.of(movimiento),
                service.buscarOperacion(operationKey)
        );
    }

    @Test
    void debeAceptarReintentoConLosMismosDatos() {

        assertDoesNotThrow(() ->
                service.validarOperacionExistente(
                        movimiento,
                        1L,
                        TipoMovimiento.DESCUENTO_VENTA,
                        4,
                        101L,
                        null,
                        null,
                        2L
                )
        );
    }

    @Test
    void debeRechazarMismaClaveConCantidadDiferente() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.validarOperacionExistente(
                        movimiento,
                        1L,
                        TipoMovimiento.DESCUENTO_VENTA,
                        8,
                        101L,
                        null,
                        null,
                        2L
                )
        );

        assertEquals(409, exception.getStatusCode().value());
    }

    @Test
    void debeRechazarMismaClaveConVentaDiferente() {

        assertThrows(
                ResponseStatusException.class,
                () -> service.validarOperacionExistente(
                        movimiento,
                        1L,
                        TipoMovimiento.DESCUENTO_VENTA,
                        4,
                        102L,
                        null,
                        null,
                        2L
                )
        );
    }

    @Test
    void debeRechazarMismaClaveConUsuarioDiferente() {

        assertThrows(
                ResponseStatusException.class,
                () -> service.validarOperacionExistente(
                        movimiento,
                        1L,
                        TipoMovimiento.DESCUENTO_VENTA,
                        4,
                        101L,
                        null,
                        null,
                        3L
                )
        );
    }

    @Test
    void debeRechazarReposicionDuplicada() {

        when(movimientoRepository.existsByOperacionOrigenKey(operationKey))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.validarReposicionUnica(operationKey)
        );

        assertEquals(409, exception.getStatusCode().value());
    }

    @Test
    void debePermitirPrimeraReposicion() {

        when(movimientoRepository.existsByOperacionOrigenKey(operationKey))
                .thenReturn(false);

        assertDoesNotThrow(
                () -> service.validarReposicionUnica(operationKey)
        );
    }
}
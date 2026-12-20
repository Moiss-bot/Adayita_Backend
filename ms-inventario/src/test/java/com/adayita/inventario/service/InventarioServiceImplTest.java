package com.adayita.inventario.service;

import com.adayita.inventario.dto.*;
import com.adayita.inventario.mapper.InventarioMapper;
import com.adayita.inventario.mapper.MovimientoInventarioMapper;
import com.adayita.inventario.model.*;
import com.adayita.inventario.repository.InventarioRepository;
import com.adayita.inventario.repository.MovimientoInventarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventarioServiceImplTest {

    @Mock
    private InventarioRepository inventarioRepository;

    @Mock
    private MovimientoInventarioRepository movimientoRepository;

    @Mock
    private InventarioMapper inventarioMapper;

    @Mock
    private MovimientoInventarioMapper movimientoMapper;

    @Mock
    private InventarioIdempotenteService idempotenteService;

    @InjectMocks
    private InventarioServiceImpl service;

    private Inventario inventario;

    @BeforeEach
    void setUp() {

        inventario = new Inventario();

        inventario.setId(1L);

        inventario.setFecha(
                LocalDate.now(ZoneId.of("America/Lima"))
        );

        inventario.setCuartosIniciales(40);
        inventario.setCuartosDisponibles(40);
        inventario.setStockMinimo(8);
        inventario.setEstado(EstadoInventario.ABIERTO);
        inventario.setUsuarioAperturaId(1L);
        inventario.setFechaApertura(Instant.now());
    }

    @Test
    void debeRegistrarDiezPollosComoCuarentaCuartos() {

        InventarioInicialRequest request =
                new InventarioInicialRequest(
                        UUID.randomUUID(),
                        10,
                        2
                );

        when(inventarioRepository.save(any(Inventario.class)))
                .thenAnswer(invocation -> {

                    Inventario nuevo = invocation.getArgument(0);

                    nuevo.setId(1L);

                    assertEquals(40, nuevo.getCuartosIniciales());
                    assertEquals(40, nuevo.getCuartosDisponibles());
                    assertEquals(8, nuevo.getStockMinimo());

                    assertEquals(
                            EstadoInventario.ABIERTO,
                            nuevo.getEstado()
                    );

                    return nuevo;
                });

        when(movimientoRepository.save(any(MovimientoInventario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.registrarInicial(request, 1L);

        verify(inventarioRepository).save(any(Inventario.class));

        verify(movimientoRepository)
                .save(argThat(movimiento ->
                        movimiento.getTipo() == TipoMovimiento.INICIAL
                                && movimiento.getCantidadCuartos() == 40
                ));
    }

    @Test
    void debeRegistrarInventarioInicialCero() {

        InventarioInicialRequest request =
                new InventarioInicialRequest(
                        UUID.randomUUID(),
                        0,
                        0
                );

        when(inventarioRepository.save(any(Inventario.class)))
                .thenAnswer(invocation -> {

                    Inventario nuevo = invocation.getArgument(0);

                    nuevo.setId(1L);

                    assertEquals(0, nuevo.getCuartosIniciales());
                    assertEquals(0, nuevo.getCuartosDisponibles());
                    assertEquals(0, nuevo.getStockMinimo());

                    assertEquals(
                            EstadoInventario.ABIERTO,
                            nuevo.getEstado()
                    );

                    return nuevo;
                });

        when(movimientoRepository.save(any(MovimientoInventario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.registrarInicial(request, 1L);

        verify(inventarioRepository).save(any(Inventario.class));

        verify(movimientoRepository)
                .save(argThat(movimiento ->
                        movimiento.getTipo() == TipoMovimiento.INICIAL
                                && movimiento.getCantidadCuartos() == 0
                ));
    }

    @Test
    void debeRechazarInventarioDuplicadoDelDia() {

        when(inventarioRepository.existsByFecha(any(LocalDate.class)))
                .thenReturn(true);

        InventarioInicialRequest request =
                new InventarioInicialRequest(
                        UUID.randomUUID(),
                        10,
                        2
                );

        assertThrows(
                ResponseStatusException.class,
                () -> service.registrarInicial(request, 1L)
        );

        verify(inventarioRepository, never())
                .save(any(Inventario.class));
    }

    @Test
    void debeAgregarCincoPollosSinModificarStockInicial() {

        prepararInventario();

        ProduccionAdicionalRequest request =
                new ProduccionAdicionalRequest(
                        UUID.randomUUID(),
                        5,
                        "Producción adicional"
                );

        service.agregarProduccion(1L, request, 2L);

        assertEquals(40, inventario.getCuartosIniciales());
        assertEquals(60, inventario.getCuartosDisponibles());

        verify(movimientoRepository)
                .save(argThat(movimiento ->
                        movimiento.getTipo()
                                == TipoMovimiento.PRODUCCION_ADICIONAL
                                && movimiento.getCantidadCuartos() == 20
                                && movimiento.getUsuarioId().equals(2L)
                ));
    }

    @Test
    void debeDescontarSietePollosYUnCuarto() {

        prepararInventario();

        DescuentoStockRequest request =
                new DescuentoStockRequest(
                        UUID.randomUUID(),
                        101L,
                        29
                );

        service.descontarStock(1L, request, 2L);

        assertEquals(11, inventario.getCuartosDisponibles());

        verify(movimientoRepository)
                .save(argThat(movimiento ->
                        movimiento.getTipo()
                                == TipoMovimiento.DESCUENTO_VENTA
                                && movimiento.getStockAnterior() == 40
                                && movimiento.getStockNuevo() == 11
                                && movimiento.getVentaId().equals(101L)
                ));
    }

    @Test
    void debeRechazarVentaConStockInsuficiente() {

        when(inventarioRepository.findOneById(1L))
                .thenReturn(Optional.of(inventario));

        DescuentoStockRequest request =
                new DescuentoStockRequest(
                        UUID.randomUUID(),
                        101L,
                        41
                );

        assertThrows(
                ResponseStatusException.class,
                () -> service.descontarStock(1L, request, 2L)
        );

        assertEquals(40, inventario.getCuartosDisponibles());

        verify(movimientoRepository, never())
                .save(any(MovimientoInventario.class));
    }

    @Test
    void debePermitirAgotarTodoElStock() {

        prepararInventario();

        DescuentoStockRequest request =
                new DescuentoStockRequest(
                        UUID.randomUUID(),
                        101L,
                        40
                );

        service.descontarStock(1L, request, 2L);

        assertEquals(0, inventario.getCuartosDisponibles());
    }

    @Test
    void debeCerrarInventarioConservandoStock() {

        prepararInventario();

        CierreInventarioRequest request =
                new CierreInventarioRequest(
                        UUID.randomUUID()
                );

        service.cerrarInventario(1L, request, 2L);

        assertEquals(
                EstadoInventario.CERRADO,
                inventario.getEstado()
        );

        assertEquals(40, inventario.getCuartosDisponibles());
        assertEquals(2L, inventario.getUsuarioCierreId());

        assertNotNull(inventario.getFechaCierre());

        verify(movimientoRepository)
                .save(argThat(movimiento ->
                        movimiento.getTipo() == TipoMovimiento.CIERRE
                                && movimiento.getCantidadCuartos() == 0
                ));
    }

    @Test
    void debeRechazarProduccionEnInventarioCerrado() {

        inventario.setEstado(EstadoInventario.CERRADO);

        when(inventarioRepository.findOneById(1L))
                .thenReturn(Optional.of(inventario));

        ProduccionAdicionalRequest request =
                new ProduccionAdicionalRequest(
                        UUID.randomUUID(),
                        5,
                        "Producción adicional"
                );

        assertThrows(
                ResponseStatusException.class,
                () -> service.agregarProduccion(1L, request, 2L)
        );

        assertEquals(40, inventario.getCuartosDisponibles());

        verify(movimientoRepository, never())
                .save(any(MovimientoInventario.class));
    }

    @Test
    void debeRechazarDescuentoEnInventarioCerrado() {

        inventario.setEstado(EstadoInventario.CERRADO);

        when(inventarioRepository.findOneById(1L))
                .thenReturn(Optional.of(inventario));

        DescuentoStockRequest request =
                new DescuentoStockRequest(
                        UUID.randomUUID(),
                        101L,
                        4
                );

        assertThrows(
                ResponseStatusException.class,
                () -> service.descontarStock(1L, request, 2L)
        );

        assertEquals(40, inventario.getCuartosDisponibles());
    }

    private void prepararInventario() {

        when(inventarioRepository.findOneById(1L))
                .thenReturn(Optional.of(inventario));

        lenient()
                .when(inventarioRepository.save(any(Inventario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(movimientoRepository.save(any(MovimientoInventario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }
}
package com.adayita.ventas.service;

import com.adayita.ventas.model.EstadoVentaOperacion;
import com.adayita.ventas.model.VentaOperacion;
import com.adayita.ventas.repository.VentaOperacionRepository;

import com.adayita.ventas.dto.CrearVentaRequest;
import com.adayita.ventas.dto.DetalleVentaRequest;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VentaIdempotenciaTest {

    private VentaOperacionRepository repository;
    private VentaOperacionInsercionService insercion;
    private VentaOperacionService service;
    private VentaRequestHashService hashService;

    private UUID clave;

    private static final String HASH = "a".repeat(64);
    private static final String OTRO_HASH = "b".repeat(64);

    @BeforeEach
    void configurar() {

        repository = mock(VentaOperacionRepository.class);

        insercion = mock(
                VentaOperacionInsercionService.class
        );

        service = new VentaOperacionService(
                repository,
                insercion
        );

        hashService = new VentaRequestHashService(
                new ObjectMapper()
        );

        clave = UUID.randomUUID();
    }

    private VentaOperacion crearOperacion() {

        VentaOperacion operacion = new VentaOperacion();

        operacion.setOperationKey(clave);
        operacion.setRequestHash(HASH);
        operacion.setUsuarioId(1L);
        operacion.setEstado(EstadoVentaOperacion.EN_PROCESO);
        operacion.setInventarioOperationKey(UUID.randomUUID());

        return operacion;
    }

    @Test
    void debeReservarNuevaOperacion() {

        VentaOperacion operacion = crearOperacion();

        when(repository.findByOperationKey(clave))
                .thenReturn(Optional.empty());

        when(insercion.insertar(clave, HASH, 1L))
                .thenReturn(operacion);

        ResultadoReservaVenta resultado =
                service.reservarConResultado(
                        clave,
                        HASH,
                        1L
                );

        assertTrue(resultado.nueva());
        assertSame(operacion, resultado.operacion());

        verify(insercion).insertar(clave, HASH, 1L);
    }

    @Test
    void debeReutilizarOperacionExistente() {

        VentaOperacion operacion = crearOperacion();

        when(repository.findByOperationKey(clave))
                .thenReturn(Optional.of(operacion));

        ResultadoReservaVenta resultado =
                service.reservarConResultado(
                        clave,
                        HASH,
                        1L
                );

        assertFalse(resultado.nueva());
        assertSame(operacion, resultado.operacion());

        verifyNoInteractions(insercion);
    }

    @Test
    void debeRechazarMismaClaveConOtraVenta() {

        when(repository.findByOperationKey(clave))
                .thenReturn(Optional.of(crearOperacion()));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.reservarConResultado(
                        clave,
                        OTRO_HASH,
                        1L
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                error.getStatusCode()
        );

        verifyNoInteractions(insercion);
    }

    @Test
    void debeRechazarOperacionDeOtroTrabajador() {

        when(repository.findByOperationKey(clave))
                .thenReturn(Optional.of(crearOperacion()));

        assertThrows(
                ResponseStatusException.class,
                () -> service.reservarConResultado(
                        clave,
                        HASH,
                        2L
                )
        );

        verifyNoInteractions(insercion);
    }

    @Test
    void debeGenerarMismoHashSinImportarOrdenDeProductos() {

        CrearVentaRequest primera = new CrearVentaRequest(
                clave,
                1L,
                List.of(
                        new DetalleVentaRequest(1L, 2),
                        new DetalleVentaRequest(2L, 1)
                ),
                List.of()
        );

        CrearVentaRequest segunda = new CrearVentaRequest(
                clave,
                1L,
                List.of(
                        new DetalleVentaRequest(2L, 1),
                        new DetalleVentaRequest(1L, 2)
                ),
                List.of()
        );

        assertEquals(
                hashService.generarHash(primera),
                hashService.generarHash(segunda)
        );
    }

    @Test
    void debeGenerarHashDiferenteSiCambiaCantidad() {

        CrearVentaRequest primera = new CrearVentaRequest(
                clave,
                1L,
                List.of(new DetalleVentaRequest(1L, 1)),
                List.of()
        );

        CrearVentaRequest segunda = new CrearVentaRequest(
                clave,
                1L,
                List.of(new DetalleVentaRequest(1L, 2)),
                List.of()
        );

        assertNotEquals(
                hashService.generarHash(primera),
                hashService.generarHash(segunda)
        );
    }

    @Test
    void debeReconocerProductosRepetidosEquivalentes() {

        CrearVentaRequest primera = new CrearVentaRequest(
                clave,
                1L,
                List.of(
                        new DetalleVentaRequest(1L, 1),
                        new DetalleVentaRequest(1L, 2)
                ),
                List.of()
        );

        CrearVentaRequest segunda = new CrearVentaRequest(
                clave,
                1L,
                List.of(
                        new DetalleVentaRequest(1L, 3)
                ),
                List.of()
        );

        assertEquals(
                hashService.generarHash(primera),
                hashService.generarHash(segunda)
        );
    }
}
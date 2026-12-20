package com.adayita.ventas.service;

import com.adayita.ventas.client.InventarioClient;
import com.adayita.ventas.dto.DescuentoStockRequest;
import com.adayita.ventas.dto.InventarioOperacionDTO;
import com.adayita.ventas.model.Venta;
import com.adayita.ventas.model.VentaOperacion;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InventarioReconciliacionServiceTest {

    private InventarioClient client;
    private InventarioReconciliacionService service;

    private Venta venta;
    private VentaOperacion operacion;
    private UUID claveInventario;

    private static final String AUTH = "Bearer token-prueba";
    private static final String INTERNAL = "token-interno-prueba";

    @BeforeEach
    void configurar() {

        client = mock(InventarioClient.class);

        service = new InventarioReconciliacionService(
                client,
                new InventarioVerificacionService(),
                INTERNAL
        );

        UUID claveVenta = UUID.randomUUID();
        claveInventario = UUID.randomUUID();

        venta = new Venta();

        ReflectionTestUtils.setField(venta, "id", 1L);

        venta.setOperationKey(claveVenta);
        venta.setInventarioId(5L);
        venta.setUsuarioId(10L);
        venta.setTotalCuartos(4);

        operacion = new VentaOperacion();

        operacion.setOperationKey(claveVenta);
        operacion.setVentaId(1L);
        operacion.setUsuarioId(10L);
        operacion.setInventarioOperationKey(claveInventario);
    }

    private InventarioOperacionDTO respuesta(
            UUID clave,
            int stockAnterior,
            int stockNuevo
    ) {

        return new InventarioOperacionDTO(
                1L,
                5L,
                clave,
                null,
                1L,
                "DESCUENTO_VENTA",
                4,
                stockAnterior,
                stockNuevo,
                null,
                10L,
                Instant.now()
        );
    }

    @Test
    void debeConfirmarDescuentoCorrecto() {

        when(client.descontarStock(
                eq(5L),
                eq(AUTH),
                eq(INTERNAL),
                any(DescuentoStockRequest.class)
        )).thenReturn(
                respuesta(claveInventario, 40, 36)
        );

        assertTrue(
                service.reconciliarDescuento(
                        venta,
                        operacion,
                        AUTH
                )
        );

        verify(client).descontarStock(
                eq(5L),
                eq(AUTH),
                eq(INTERNAL),
                argThat(request ->
                        claveInventario.equals(request.operationKey())
                                && request.cantidadCuartos() == 4
                )
        );
    }

    @Test
    void debeRechazarClaveIncorrecta() {

        when(client.descontarStock(
                eq(5L),
                eq(AUTH),
                eq(INTERNAL),
                any(DescuentoStockRequest.class)
        )).thenReturn(
                respuesta(UUID.randomUUID(), 40, 36)
        );

        assertThrows(
                ResponseStatusException.class,
                () -> service.reconciliarDescuento(
                        venta,
                        operacion,
                        AUTH
                )
        );
    }

    @Test
    void debeRechazarStockIncoherente() {

        when(client.descontarStock(
                eq(5L),
                eq(AUTH),
                eq(INTERNAL),
                any(DescuentoStockRequest.class)
        )).thenReturn(
                respuesta(claveInventario, 40, 30)
        );

        assertThrows(
                ResponseStatusException.class,
                () -> service.reconciliarDescuento(
                        venta,
                        operacion,
                        AUTH
                )
        );
    }

    @Test
    void noDebeDescontarPolloSiSoloVendeComplementos() {

        venta.setTotalCuartos(0);

        assertTrue(
                service.reconciliarDescuento(
                        venta,
                        operacion,
                        AUTH
                )
        );

        verifyNoInteractions(client);
    }

    @Test
    void noDebeConfirmarSiInventarioNoResponde() {

        when(client.descontarStock(
                eq(5L),
                eq(AUTH),
                eq(INTERNAL),
                any(DescuentoStockRequest.class)
        )).thenThrow(
                new IllegalStateException(
                        "Inventario no disponible"
                )
        );

        assertThrows(
                RuntimeException.class,
                () -> service.reconciliarDescuento(
                        venta,
                        operacion,
                        AUTH
                )
        );
    }
}
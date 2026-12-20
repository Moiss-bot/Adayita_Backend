package com.adayita.caja.service;

import com.adayita.caja.client.InventarioClient;
import com.adayita.caja.client.VentaClient;
import com.adayita.caja.dto.*;
import com.adayita.caja.mapper.CajaMapper;
import com.adayita.caja.model.Caja;
import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.TipoCaja;
import com.adayita.caja.model.PeruTime;
import com.adayita.caja.repository.CajaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CajaServiceImplTest {

    private CajaRepository repository;
    private CajaMapper mapper;
    private InventarioClient inventarioClient;
    private VentaClient ventaClient;
    private CajaPersistenciaService persistencia;
    private CajaResumenService resumenService;
    private InventarioVerificacionService verificacion;

    private CajaServiceImpl service;

    private final UUID aperturaKey = UUID.randomUUID();
    private final UUID cierreKey = UUID.randomUUID();

    private static final String AUTH = "Bearer token-prueba";
    private static final String TOKEN_VENTAS = "ventas-test";
    private static final String TOKEN_INVENTARIO = "inventario-test";

    @BeforeEach
    void configurar() {

        repository = mock(CajaRepository.class);
        mapper = mock(CajaMapper.class);
        inventarioClient = mock(InventarioClient.class);
        ventaClient = mock(VentaClient.class);
        persistencia = mock(CajaPersistenciaService.class);
        resumenService = mock(CajaResumenService.class);
        verificacion = mock(InventarioVerificacionService.class);

        service = new CajaServiceImpl(
                repository,
                mapper,
                inventarioClient,
                ventaClient,
                persistencia,
                resumenService,
                verificacion,
                TOKEN_VENTAS,
                TOKEN_INVENTARIO
        );
    }

    private AperturaCajaRequest apertura() {

        return new AperturaCajaRequest(
                aperturaKey,
                new BigDecimal("100.00"),
                10,
                2
        );
    }

    private CierreCajaRequest cierre() {

        return new CierreCajaRequest(
                cierreKey,
                new BigDecimal("150.00"),
                new BigDecimal("25.00"),
                null
        );
    }

    private Caja cajaReservada() {

        Caja caja = new Caja();

        ReflectionTestUtils.setField(caja, "id", 1L);

        caja.setFecha(PeruTime.hoy());
        caja.setAperturaOperationKey(aperturaKey);
        caja.setFondoInicial(new BigDecimal("100.00"));
        caja.setCuartosIniciales(40);
        caja.setStockMinimo(8);
        caja.setUsuarioAperturaId(2L);
        caja.setUsuarioAperturaNombre("Cajero");
        caja.setEstado(EstadoCaja.APERTURA_EN_PROCESO);

        return caja;
    }

    private Caja cajaCierre() {

        Caja caja = cajaReservada();

        caja.setInventarioId(10L);
        caja.setFechaApertura(PeruTime.ahora());
        caja.setCierreOperationKey(cierreKey);
        caja.setEstado(EstadoCaja.CIERRE_EN_PROCESO);

        return caja;
    }

    private InventarioDTO inventario(
            Caja caja,
            String estado,
            Instant fecha
    ) {

        boolean cerrado = "CERRADO".equals(estado);

        return new InventarioDTO(
                10L,
                caja.getFecha(),
                40,
                cerrado ? 12 : 40,
                cerrado ? 3 : 10,
                0,
                8,
                false,
                false,
                estado,
                2L,
                cerrado ? 2L : null,
                fecha,
                cerrado ? fecha : null
        );
    }

    private InventarioOperacionDTO movimientoInicial(Instant fecha) {

        return new InventarioOperacionDTO(
                1L,
                10L,
                aperturaKey,
                null,
                null,
                "INICIAL",
                40,
                0,
                40,
                null,
                2L,
                fecha
        );
    }

    private JornadaVentaDTO jornada(
            Caja caja,
            String estado,
            Long pendientes
    ) {

        Instant ahora = PeruTime.ahora();

        boolean abierta = "ABIERTA".equals(estado);
        boolean cerrada = "CERRADA".equals(estado);

        return new JornadaVentaDTO(
                1L,
                10L,
                caja.getFecha(),
                estado,
                aperturaKey,
                abierta ? null : cierreKey,
                ahora,
                abierta ? null : ahora,
                cerrada ? ahora : null,
                pendientes,
                2L,
                new BigDecimal("100.00"),
                new BigDecimal("50.00"),
                new BigDecimal("25.00"),
                new BigDecimal("25.00")
        );
    }

    @Test
    void debeAbrirCajaInventarioYVentasEnOrden() {

        Caja caja = cajaReservada();
        Instant fecha = PeruTime.ahora();

        var request = apertura();

        var solicitudInventario =
                new InventarioInicialRequest(aperturaKey, 10, 2);

        var solicitudJornada =
                new AbrirJornadaRequest(
                        aperturaKey, 1L, 10L, caja.getFecha()
                );

        var movimiento = movimientoInicial(fecha);
        var inventario = inventario(caja, "ABIERTO", fecha);
        var jornada = jornada(caja, "ABIERTA", 0L);

        CajaResponse response = mock(CajaResponse.class);

        when(persistencia.reservarApertura(
                request, 2L, "Cajero"
        )).thenReturn(caja);

        when(inventarioClient.registrarInicial(
                AUTH, TOKEN_INVENTARIO, solicitudInventario
        )).thenReturn(movimiento);

        when(inventarioClient.obtenerInventario(10L, AUTH))
                .thenReturn(inventario);

        when(ventaClient.abrirJornada(
                AUTH, TOKEN_VENTAS, solicitudJornada
        )).thenReturn(jornada);

        when(persistencia.confirmarApertura(
                1L, aperturaKey, 10L, fecha
        )).thenReturn(caja);

        when(mapper.toResponse(caja)).thenReturn(response);

        CajaResponse resultado = service.abrirCaja(
                request, 2L, "Cajero", AUTH
        );

        assertSame(response, resultado);

        InOrder orden = inOrder(
                persistencia,
                inventarioClient,
                verificacion,
                ventaClient
        );

        orden.verify(persistencia).reservarApertura(
                request, 2L, "Cajero"
        );

        orden.verify(inventarioClient).registrarInicial(
                AUTH, TOKEN_INVENTARIO, solicitudInventario
        );

        orden.verify(inventarioClient)
                .obtenerInventario(10L, AUTH);

        orden.verify(verificacion)
                .validarApertura(caja, movimiento, inventario);

        orden.verify(ventaClient).abrirJornada(
                AUTH, TOKEN_VENTAS, solicitudJornada
        );

        orden.verify(persistencia).confirmarApertura(
                1L, aperturaKey, 10L, fecha
        );
    }

    @Test
    void debeDevolverCajaAbiertaSinRepetirOperacionesRemotas() {

        Caja caja = cajaReservada();

        caja.setFechaApertura(PeruTime.ahora());
        caja.setEstado(EstadoCaja.ABIERTA);

        var request = apertura();
        CajaResponse response = mock(CajaResponse.class);

        when(persistencia.reservarApertura(
                request, 2L, "Cajero"
        )).thenReturn(caja);

        when(mapper.toResponse(caja)).thenReturn(response);

        assertSame(
                response,
                service.abrirCaja(request, 2L, "Cajero", AUTH)
        );

        verifyNoInteractions(inventarioClient, ventaClient);
    }

    @Test
    void debeMarcarRevisionSiInventarioNoResponde() {

        Caja caja = cajaReservada();
        var request = apertura();

        when(persistencia.reservarApertura(
                request, 2L, "Cajero"
        )).thenReturn(caja);

        when(inventarioClient.registrarInicial(
                eq(AUTH),
                eq(TOKEN_INVENTARIO),
                any(InventarioInicialRequest.class)
        )).thenThrow(new IllegalStateException("Servicio caído"));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.abrirCaja(
                        request, 2L, "Cajero", AUTH
                )
        );

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                error.getStatusCode()
        );

        verify(persistencia).marcarRevision(
                eq(1L), eq(aperturaKey), anyString()
        );

        verifyNoInteractions(ventaClient);

        verify(persistencia, never()).confirmarApertura(
                anyLong(), any(), anyLong(), any()
        );
    }

    @Test
    void debeImpedirAperturaSinTokenDeUsuario() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.abrirCaja(
                        apertura(), 2L, "Cajero", null
                )
        );

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());

        verifyNoInteractions(
                persistencia, inventarioClient, ventaClient
        );
    }

    @Test
    void debeImpedirAperturaSinTokenInternoDeInventario() {

        CajaServiceImpl sinToken = new CajaServiceImpl(
                repository,
                mapper,
                inventarioClient,
                ventaClient,
                persistencia,
                resumenService,
                verificacion,
                TOKEN_VENTAS,
                ""
        );

        var error = assertThrows(
                ResponseStatusException.class,
                () -> sinToken.abrirCaja(
                        apertura(), 2L, "Cajero", AUTH
                )
        );

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                error.getStatusCode()
        );

        verifyNoInteractions(
                persistencia, inventarioClient, ventaClient
        );
    }

    @Test
    void debeEsperarVentasPendientesAntesDeCerrarInventario() {

        Caja caja = cajaCierre();
        var request = cierre();

        when(persistencia.reservarCierre(
                1L, request, 2L, "Cajero"
        )).thenReturn(caja);

        when(ventaClient.cerrarJornada(
                1L,
                AUTH,
                TOKEN_VENTAS,
                new CerrarJornadaRequest(cierreKey)
        )).thenReturn(
                jornada(caja, "CIERRE_EN_PROCESO", 2L)
        );

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.cerrarCaja(
                        1L, request, 2L, "Cajero", AUTH
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verifyNoInteractions(inventarioClient);

        verify(persistencia, never()).marcarRevision(
                anyLong(), any(), anyString()
        );

        verify(persistencia, never()).confirmarCierre(
                anyLong(), any(), any(), any()
        );
    }

    @Test
    void debeCerrarVentasInventarioYCajaEnOrden() {

        Caja caja = cajaCierre();
        var request = cierre();

        Instant fecha = PeruTime.ahora();

        var jornada = jornada(caja, "CERRADA", 0L);
        var inventario = inventario(caja, "CERRADO", fecha);

        var movimiento = new InventarioOperacionDTO(
                2L,
                10L,
                cierreKey,
                null,
                null,
                "CIERRE",
                0,
                12,
                12,
                null,
                2L,
                fecha
        );

        CajaResponse response = mock(CajaResponse.class);

        when(persistencia.reservarCierre(
                1L, request, 2L, "Cajero"
        )).thenReturn(caja);

        when(ventaClient.cerrarJornada(
                1L, AUTH, TOKEN_VENTAS,
                new CerrarJornadaRequest(cierreKey)
        )).thenReturn(jornada);

        when(inventarioClient.cerrarInventario(
                10L, AUTH, TOKEN_INVENTARIO,
                new CierreInventarioRequest(cierreKey)
        )).thenReturn(movimiento);

        when(inventarioClient.obtenerInventario(10L, AUTH))
                .thenReturn(inventario);

        when(persistencia.confirmarCierre(
                1L, cierreKey, jornada, fecha
        )).thenReturn(caja);

        when(mapper.toResponse(caja)).thenReturn(response);

        assertSame(
                response,
                service.cerrarCaja(
                        1L, request, 2L, "Cajero", AUTH
                )
        );

        InOrder orden = inOrder(
                ventaClient,
                inventarioClient,
                verificacion,
                persistencia
        );

        orden.verify(ventaClient).cerrarJornada(
                1L, AUTH, TOKEN_VENTAS,
                new CerrarJornadaRequest(cierreKey)
        );

        orden.verify(inventarioClient).cerrarInventario(
                10L, AUTH, TOKEN_INVENTARIO,
                new CierreInventarioRequest(cierreKey)
        );

        orden.verify(inventarioClient)
                .obtenerInventario(10L, AUTH);

        orden.verify(verificacion)
                .validarCierre(caja, movimiento, inventario);

        orden.verify(persistencia).confirmarCierre(
                1L, cierreKey, jornada, fecha
        );
    }

    @Test
    void debeDevolverCajaCerradaSinCerrarDosVeces() {

        Caja caja = cajaCierre();
        caja.setEstado(EstadoCaja.CERRADA);

        var request = cierre();

        CajaResponse response = mock(CajaResponse.class);

        when(persistencia.reservarCierre(
                1L, request, 2L, "Cajero"
        )).thenReturn(caja);

        when(mapper.toResponse(caja)).thenReturn(response);

        assertSame(
                response,
                service.cerrarCaja(
                        1L, request, 2L, "Cajero", AUTH
                )
        );

        verifyNoInteractions(ventaClient, inventarioClient);
    }

    @Test
    void debeAbrirCobranzaSinLlamarInventario() {
        Caja caja = cajaReservada();
        caja.setTipo(TipoCaja.COBRANZAS);
        caja.setCuartosIniciales(0);
        caja.setStockMinimo(0);
        var request = new AperturaCajaRequest(aperturaKey, BigDecimal.ZERO, 0, 0, TipoCaja.COBRANZAS);
        Instant ahora = PeruTime.ahora();
        var jornada = new JornadaVentaDTO(1L, null, caja.getFecha(), "ABIERTA",
                aperturaKey, null, ahora, null, null, 0L, 0L,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        when(persistencia.reservarApertura(request, 2L, "Cajero")).thenReturn(caja);
        when(ventaClient.abrirJornada(AUTH, TOKEN_VENTAS,
                new AbrirJornadaRequest(aperturaKey, 1L, null, caja.getFecha()))).thenReturn(jornada);
        when(persistencia.confirmarApertura(1L, aperturaKey, null, ahora)).thenReturn(caja);
        var esperado = mock(CajaResponse.class);
        when(mapper.toResponse(caja)).thenReturn(esperado);

        assertSame(esperado, service.abrirCaja(request, 2L, "Cajero", AUTH));
        verifyNoInteractions(inventarioClient, verificacion);
        verify(persistencia).confirmarApertura(1L, aperturaKey, null, ahora);
    }

    @Test
    void debeCerrarCobranzaSinCerrarInventario() {
        Caja caja = cajaCierre();
        caja.setTipo(TipoCaja.COBRANZAS);
        caja.setInventarioId(null);
        caja.setCuartosIniciales(0);
        caja.setStockMinimo(0);
        Instant ahora = PeruTime.ahora();
        var request = cierre();
        var jornada = new JornadaVentaDTO(1L, null, caja.getFecha(), "CERRADA",
                aperturaKey, cierreKey, caja.getFechaApertura(), ahora, ahora, 0L, 0L,
                BigDecimal.ZERO, new BigDecimal("150.00"), new BigDecimal("25.00"), BigDecimal.ZERO);
        when(persistencia.reservarCierre(1L, request, 2L, "Cajero")).thenReturn(caja);
        when(ventaClient.cerrarJornada(1L, AUTH, TOKEN_VENTAS,
                new CerrarJornadaRequest(cierreKey))).thenReturn(jornada);
        when(persistencia.confirmarCierre(1L, cierreKey, jornada, ahora)).thenReturn(caja);
        var esperado = mock(CajaResponse.class);
        when(mapper.toResponse(caja)).thenReturn(esperado);

        assertSame(esperado, service.cerrarCaja(1L, request, 2L, "Cajero", AUTH));
        verifyNoInteractions(inventarioClient, verificacion);
        verify(persistencia).confirmarCierre(1L, cierreKey, jornada, ahora);
    }
}
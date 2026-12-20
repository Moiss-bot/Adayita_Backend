package com.adayita.caja.service;

import com.adayita.caja.client.VentaClient;
import com.adayita.caja.dto.JornadaVentaDTO;
import com.adayita.caja.dto.ResumenCajaResponse;
import com.adayita.caja.model.Caja;
import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.MovimientoCaja;
import com.adayita.caja.model.PeruTime;
import com.adayita.caja.model.TipoMovimientoCaja;
import com.adayita.caja.repository.MovimientoCajaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CajaResumenServiceTest {

    private VentaClient ventaClient;
    private MovimientoCajaRepository movimientoRepository;
    private CajaPersistenciaService persistencia;
    private CajaResumenService service;

    private static final String AUTH = "Bearer token-prueba";
    private static final String TOKEN = "ventas-test";

    private final UUID aperturaKey = UUID.randomUUID();

    @BeforeEach
    void configurar() {

        ventaClient = mock(VentaClient.class);
        movimientoRepository = mock(MovimientoCajaRepository.class);
        persistencia = mock(CajaPersistenciaService.class);

        service = new CajaResumenService(
                ventaClient,
                movimientoRepository,
                persistencia,
                TOKEN
        );
    }

    private Caja cajaAbierta() {

        Caja caja = new Caja();

        ReflectionTestUtils.setField(caja, "id", 1L);

        caja.setFecha(PeruTime.hoy());
        caja.setInventarioId(10L);
        caja.setAperturaOperationKey(aperturaKey);
        caja.setFondoInicial(new BigDecimal("100.00"));
        caja.setEstado(EstadoCaja.ABIERTA);

        return caja;
    }

    private JornadaVentaDTO jornada(
            Caja caja,
            Long cajaId,
            String ventas,
            String efectivo,
            String yape,
            String deuda
    ) {

        return new JornadaVentaDTO(
                cajaId,
                10L,
                caja.getFecha(),
                "ABIERTA",
                aperturaKey,
                null,
                PeruTime.ahora(),
                null,
                null,
                0L,
                3L,
                new BigDecimal(ventas),
                new BigDecimal(efectivo),
                new BigDecimal(yape),
                new BigDecimal(deuda)
        );
    }

    private MovimientoCaja movimiento(
            TipoMovimientoCaja tipo,
            String monto
    ) {

        MovimientoCaja movimiento = new MovimientoCaja();

        movimiento.setTipo(tipo);
        movimiento.setMonto(new BigDecimal(monto));

        return movimiento;
    }

    private void comprobarMonto(String esperado, BigDecimal actual) {

        assertNotNull(actual);
        assertEquals(0, new BigDecimal(esperado).compareTo(actual));
    }

    @Test
    void debeCalcularResumenCorrectamente() {

        Caja caja = cajaAbierta();

        when(persistencia.obtenerPorId(1L))
                .thenReturn(caja);

        when(ventaClient.consultarJornada(1L, AUTH, TOKEN))
                .thenReturn(
                        jornada(caja, 1L, "151", "25", "50", "76")
                );

        when(movimientoRepository
                .findByCaja_IdOrderByFechaHoraAscIdAsc(1L))
                .thenReturn(
                        List.of(
                                movimiento(TipoMovimientoCaja.INGRESO, "20"),
                                movimiento(TipoMovimientoCaja.EGRESO, "10")
                        )
                );

        ResumenCajaResponse resultado =
                service.consultarResumen(1L, AUTH);

        assertEquals(3L, resultado.cantidadVentas());

        comprobarMonto("151", resultado.totalVentas());
        comprobarMonto("25", resultado.totalEfectivo());
        comprobarMonto("50", resultado.totalYape());
        comprobarMonto("75", resultado.totalCobrado());
        comprobarMonto("76", resultado.totalDeuda());
        comprobarMonto("20", resultado.totalIngresos());
        comprobarMonto("10", resultado.totalEgresos());
        comprobarMonto("135", resultado.efectivoEsperado());
        comprobarMonto("50", resultado.yapeEsperado());
    }

    @Test
    void debeAceptarCobrosSuperioresALasVentasDelDia() {

        Caja caja = cajaAbierta();

        when(persistencia.obtenerPorId(1L))
                .thenReturn(caja);

        when(ventaClient.consultarJornada(1L, AUTH, TOKEN))
                .thenReturn(
                        jornada(caja, 1L, "100", "120", "30", "0")
                );

        ResumenCajaResponse resultado =
                service.consultarResumen(1L, AUTH);

        comprobarMonto("100", resultado.totalVentas());
        comprobarMonto("150", resultado.totalCobrado());
        comprobarMonto("220", resultado.efectivoEsperado());

        // Puede cobrarse una deuda de un día anterior.
        assertTrue(
                resultado.totalCobrado()
                        .compareTo(resultado.totalVentas()) > 0
        );
    }

    @Test
    void debeConsultarCajaCerradaSinContactarVentas() {

        Caja caja = cajaAbierta();

        caja.setEstado(EstadoCaja.CERRADA);
        caja.setCantidadVentas(3L);
        caja.setTotalVentas(new BigDecimal("151"));
        caja.setTotalEfectivo(new BigDecimal("25"));
        caja.setTotalYape(new BigDecimal("50"));
        caja.setTotalDeuda(new BigDecimal("76"));
        caja.setTotalIngresos(new BigDecimal("20"));
        caja.setTotalEgresos(new BigDecimal("10"));
        caja.setEfectivoEsperado(new BigDecimal("135"));

        when(persistencia.obtenerPorId(1L))
                .thenReturn(caja);

        ResumenCajaResponse resultado =
                service.consultarResumen(1L, AUTH);

        assertEquals(EstadoCaja.CERRADA, resultado.estado());

        comprobarMonto("151", resultado.totalVentas());
        comprobarMonto("76", resultado.totalDeuda());
        comprobarMonto("135", resultado.efectivoEsperado());

        verifyNoInteractions(ventaClient, movimientoRepository);
    }

    @Test
    void debeRechazarJornadaDeOtraCaja() {

        Caja caja = cajaAbierta();

        when(persistencia.obtenerPorId(1L))
                .thenReturn(caja);

        when(ventaClient.consultarJornada(1L, AUTH, TOKEN))
                .thenReturn(
                        jornada(caja, 99L, "100", "50", "50", "0")
                );

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarResumen(1L, AUTH)
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());

        verifyNoInteractions(movimientoRepository);
    }

    @Test
    void debeRechazarMontosRemotosNegativos() {

        Caja caja = cajaAbierta();

        when(persistencia.obtenerPorId(1L))
                .thenReturn(caja);

        when(ventaClient.consultarJornada(1L, AUTH, TOKEN))
                .thenReturn(
                        jornada(caja, 1L, "100", "-10", "50", "0")
                );

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarResumen(1L, AUTH)
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());

        verifyNoInteractions(movimientoRepository);
    }

    @Test
    void debeRechazarDeudaSuperiorAlTotalVendido() {

        Caja caja = cajaAbierta();

        when(persistencia.obtenerPorId(1L))
                .thenReturn(caja);

        when(ventaClient.consultarJornada(1L, AUTH, TOKEN))
                .thenReturn(
                        jornada(caja, 1L, "100", "0", "0", "200")
                );

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarResumen(1L, AUTH)
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void debeRechazarResumenDuranteApertura() {

        Caja caja = cajaAbierta();
        caja.setEstado(EstadoCaja.APERTURA_EN_PROCESO);

        when(persistencia.obtenerPorId(1L))
                .thenReturn(caja);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarResumen(1L, AUTH)
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verifyNoInteractions(ventaClient, movimientoRepository);
    }

    @Test
    void debeRechazarConsultaSinTokenDeAcceso() {

        when(persistencia.obtenerPorId(1L))
                .thenReturn(cajaAbierta());

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarResumen(1L, null)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());

        verifyNoInteractions(ventaClient);
    }
}
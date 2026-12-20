package com.adayita.caja.service;

import com.adayita.caja.dto.MovimientoCajaRequest;
import com.adayita.caja.dto.MovimientoCajaResponse;
import com.adayita.caja.mapper.MovimientoCajaMapper;
import com.adayita.caja.model.Caja;
import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.MovimientoCaja;
import com.adayita.caja.model.PeruTime;
import com.adayita.caja.model.TipoMovimientoCaja;
import com.adayita.caja.repository.CajaRepository;
import com.adayita.caja.repository.MovimientoCajaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MovimientoCajaServiceTest {

    private MovimientoCajaRepository movimientoRepository;
    private CajaRepository cajaRepository;
    private MovimientoCajaMapper mapper;
    private MovimientoCajaService service;

    private final UUID operationKey = UUID.randomUUID();

    @BeforeEach
    void configurar() {

        movimientoRepository =
                mock(MovimientoCajaRepository.class);

        cajaRepository = mock(CajaRepository.class);
        mapper = mock(MovimientoCajaMapper.class);

        service = new MovimientoCajaService(
                movimientoRepository,
                cajaRepository,
                mapper
        );

        when(movimientoRepository.saveAndFlush(
                any(MovimientoCaja.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Caja cajaAbierta() {

        Caja caja = new Caja();

        ReflectionTestUtils.setField(caja, "id", 1L);

        caja.setFecha(PeruTime.hoy());
        caja.setEstado(EstadoCaja.ABIERTA);

        return caja;
    }

    private MovimientoCajaRequest solicitud(
            TipoMovimientoCaja tipo,
            String monto
    ) {

        return new MovimientoCajaRequest(
                operationKey,
                tipo,
                new BigDecimal(monto),
                "Compra de insumos"
        );
    }

    @Test
    void debeRegistrarIngresoDeEfectivo() {

        Caja caja = cajaAbierta();

        when(cajaRepository.findOneById(1L))
                .thenReturn(Optional.of(caja));

        MovimientoCajaResponse respuesta =
                mock(MovimientoCajaResponse.class);

        when(mapper.toResponse(any(MovimientoCaja.class)))
                .thenReturn(respuesta);

        var request = new MovimientoCajaRequest(
                operationKey,
                TipoMovimientoCaja.INGRESO,
                new BigDecimal("50.00"),
                "Ingreso adicional"
        );

        var resultado = service.registrarMovimiento(
                1L, request, 2L, "Cajero"
        );

        assertSame(respuesta, resultado);

        ArgumentCaptor<MovimientoCaja> captor =
                ArgumentCaptor.forClass(MovimientoCaja.class);

        verify(movimientoRepository)
                .saveAndFlush(captor.capture());

        MovimientoCaja guardado = captor.getValue();

        assertSame(caja, guardado.getCaja());
        assertEquals(operationKey, guardado.getOperationKey());

        assertEquals(
                TipoMovimientoCaja.INGRESO,
                guardado.getTipo()
        );

        assertEquals(
                new BigDecimal("50.00"),
                guardado.getMonto()
        );

        assertEquals(2L, guardado.getUsuarioId());
        assertEquals("Cajero", guardado.getUsuarioNombre());
        assertEquals("Ingreso adicional", guardado.getMotivo());
    }

    @Test
    void debeRegistrarEgresoDeEfectivo() {

        when(cajaRepository.findOneById(1L))
                .thenReturn(Optional.of(cajaAbierta()));

        service.registrarMovimiento(
                1L,
                solicitud(TipoMovimientoCaja.EGRESO, "20.00"),
                2L,
                "Cajero"
        );

        ArgumentCaptor<MovimientoCaja> captor =
                ArgumentCaptor.forClass(MovimientoCaja.class);

        verify(movimientoRepository)
                .saveAndFlush(captor.capture());

        MovimientoCaja movimiento = captor.getValue();

        assertEquals(
                TipoMovimientoCaja.EGRESO,
                movimiento.getTipo()
        );

        assertEquals(
                new BigDecimal("20.00"),
                movimiento.getMonto()
        );
    }

    @Test
    void debeRechazarMontoCero() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarMovimiento(
                        1L,
                        solicitud(TipoMovimientoCaja.INGRESO, "0"),
                        2L,
                        "Cajero"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());

        verifyNoInteractions(
                cajaRepository, movimientoRepository
        );
    }

    @Test
    void debeRechazarMontoNegativo() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarMovimiento(
                        1L,
                        solicitud(TipoMovimientoCaja.EGRESO, "-10"),
                        2L,
                        "Cajero"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());

        verifyNoInteractions(
                cajaRepository, movimientoRepository
        );
    }

    @Test
    void debeRechazarMovimientoSinMotivo() {

        var request = new MovimientoCajaRequest(
                operationKey,
                TipoMovimientoCaja.EGRESO,
                new BigDecimal("10.00"),
                " "
        );

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarMovimiento(
                        1L, request, 2L, "Cajero"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());

        verifyNoInteractions(
                cajaRepository, movimientoRepository
        );
    }

    @Test
    void debeRechazarMovimientoEnCajaCerrada() {

        Caja caja = cajaAbierta();

        caja.setEstado(EstadoCaja.CERRADA);

        when(cajaRepository.findOneById(1L))
                .thenReturn(Optional.of(caja));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarMovimiento(
                        1L,
                        solicitud(TipoMovimientoCaja.EGRESO, "10"),
                        2L,
                        "Cajero"
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(movimientoRepository, never())
                .saveAndFlush(any(MovimientoCaja.class));
    }

    @Test
    void debeRechazarMovimientoDuranteCierre() {

        Caja caja = cajaAbierta();

        caja.setEstado(EstadoCaja.CIERRE_EN_PROCESO);

        when(cajaRepository.findOneById(1L))
                .thenReturn(Optional.of(caja));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarMovimiento(
                        1L,
                        solicitud(TipoMovimientoCaja.INGRESO, "10"),
                        2L,
                        "Cajero"
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(movimientoRepository, never())
                .saveAndFlush(any(MovimientoCaja.class));
    }

    @Test
    void debeRechazarMovimientoDeJornadaAnterior() {

        Caja caja = cajaAbierta();

        caja.setFecha(PeruTime.hoy().minusDays(1));

        when(cajaRepository.findOneById(1L))
                .thenReturn(Optional.of(caja));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarMovimiento(
                        1L,
                        solicitud(TipoMovimientoCaja.INGRESO, "10"),
                        2L,
                        "Cajero"
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(movimientoRepository, never())
                .saveAndFlush(any(MovimientoCaja.class));
    }

    @Test
    void debeEvitarMovimientosDuplicados() {

        Caja caja = cajaAbierta();

        MovimientoCaja existente = new MovimientoCaja();

        existente.setCaja(caja);
        existente.setOperationKey(operationKey);
        existente.setUsuarioId(2L);
        existente.setTipo(TipoMovimientoCaja.EGRESO);
        existente.setMonto(new BigDecimal("20.00"));
        existente.setMotivo("Compra de insumos");

        when(cajaRepository.findOneById(1L))
                .thenReturn(Optional.of(caja));

        when(movimientoRepository.findByOperationKey(operationKey))
                .thenReturn(Optional.of(existente));

        MovimientoCajaResponse respuesta =
                mock(MovimientoCajaResponse.class);

        when(mapper.toResponse(existente))
                .thenReturn(respuesta);

        var resultado = service.registrarMovimiento(
                1L,
                solicitud(TipoMovimientoCaja.EGRESO, "20.00"),
                2L,
                "Cajero"
        );

        assertSame(respuesta, resultado);

        verify(movimientoRepository, never())
                .saveAndFlush(any(MovimientoCaja.class));
    }

    @Test
    void debeRechazarMismaClaveConMontoDiferente() {

        Caja caja = cajaAbierta();

        MovimientoCaja existente = new MovimientoCaja();

        existente.setCaja(caja);
        existente.setOperationKey(operationKey);
        existente.setUsuarioId(2L);
        existente.setTipo(TipoMovimientoCaja.EGRESO);
        existente.setMonto(new BigDecimal("20.00"));
        existente.setMotivo("Compra de insumos");

        when(cajaRepository.findOneById(1L))
                .thenReturn(Optional.of(caja));

        when(movimientoRepository.findByOperationKey(operationKey))
                .thenReturn(Optional.of(existente));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarMovimiento(
                        1L,
                        solicitud(TipoMovimientoCaja.EGRESO, "30.00"),
                        2L,
                        "Cajero"
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(movimientoRepository, never())
                .saveAndFlush(any(MovimientoCaja.class));
    }

    @Test
    void debeListarMovimientosPorCaja() {

        when(cajaRepository.existsById(1L))
                .thenReturn(true);

        List<MovimientoCaja> movimientos =
                List.of(new MovimientoCaja());

        MovimientoCajaResponse respuesta =
                mock(MovimientoCajaResponse.class);

        when(movimientoRepository
                .findByCaja_IdOrderByFechaHoraAscIdAsc(1L))
                .thenReturn(movimientos);

        when(mapper.toResponseList(movimientos))
                .thenReturn(List.of(respuesta));

        var resultado = service.listarPorCaja(1L);

        assertEquals(1, resultado.size());
        assertSame(respuesta, resultado.getFirst());
    }
}
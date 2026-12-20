package com.adayita.caja.service;

import com.adayita.caja.dto.AperturaCajaRequest;
import com.adayita.caja.dto.CierreCajaRequest;
import com.adayita.caja.dto.JornadaVentaDTO;
import com.adayita.caja.model.Caja;
import com.adayita.caja.model.TipoCaja;
import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.MovimientoCaja;
import com.adayita.caja.model.PeruTime;
import com.adayita.caja.model.TipoMovimientoCaja;
import com.adayita.caja.repository.CajaRepository;
import com.adayita.caja.repository.MovimientoCajaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CajaPersistenciaServiceTest {

    private CajaRepository repository;
    private MovimientoCajaRepository movimientoRepository;
    private EntityManager entityManager;
    private CajaPersistenciaService service;

    private final UUID aperturaKey = UUID.randomUUID();
    private final UUID cierreKey = UUID.randomUUID();

    @BeforeEach
    void configurar() {

        repository = mock(CajaRepository.class);
        movimientoRepository = mock(MovimientoCajaRepository.class);
        entityManager = mock(EntityManager.class);

        Query query = mock(Query.class);

        when(entityManager.createNativeQuery(anyString()))
                .thenReturn(query);

        when(query.setParameter(eq("clave"), any()))
                .thenReturn(query);

        when(query.getSingleResult()).thenReturn(1);

        when(repository.saveAndFlush(any(Caja.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service = new CajaPersistenciaService(
                repository,
                movimientoRepository,
                entityManager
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

    private Caja cajaAbierta() {

        Caja caja = new Caja();

        ReflectionTestUtils.setField(caja, "id", 1L);

        caja.setFecha(PeruTime.hoy());
        caja.setAperturaOperationKey(aperturaKey);
        caja.setFondoInicial(new BigDecimal("100.00"));
        caja.setCuartosIniciales(40);
        caja.setStockMinimo(8);
        caja.setUsuarioAperturaId(2L);
        caja.setUsuarioAperturaNombre("Cajero");
        caja.setInventarioId(10L);
        caja.setFechaApertura(PeruTime.ahora());
        caja.setEstado(EstadoCaja.ABIERTA);

        return caja;
    }

    private CierreCajaRequest cierre() {

        return new CierreCajaRequest(
                cierreKey,
                new BigDecimal("185.00"),
                new BigDecimal("50.00"),
                "Cierre de jornada"
        );
    }

    private void comprobarMonto(String esperado, BigDecimal actual) {

        assertNotNull(actual);
        assertEquals(0, new BigDecimal(esperado).compareTo(actual));
    }

    @Test
    void debeReservarAperturaCorrectamente() {

        Caja resultado = service.reservarApertura(
                apertura(),
                2L,
                " Cajero "
        );

        assertEquals(EstadoCaja.APERTURA_EN_PROCESO,
                resultado.getEstado());

        assertEquals(40, resultado.getCuartosIniciales());
        assertEquals(8, resultado.getStockMinimo());
        assertEquals(aperturaKey, resultado.getAperturaOperationKey());
        assertEquals(2L, resultado.getUsuarioAperturaId());
        assertEquals("Cajero", resultado.getUsuarioAperturaNombre());

        comprobarMonto("100.00", resultado.getFondoInicial());

        verify(repository).saveAndFlush(any(Caja.class));
    }

    @Test
    void debeRechazarAperturaConPollosNegativos() {

        var solicitud = new AperturaCajaRequest(
                aperturaKey,
                BigDecimal.ZERO,
                -1,
                0
        );

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.reservarApertura(
                        solicitud, 2L, "Cajero"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());

        verifyNoInteractions(repository, entityManager);
    }

    @Test
    void debeReservarAperturaSinPollos() {
        var solicitud = new AperturaCajaRequest(aperturaKey, BigDecimal.ZERO, 0, 0);
        Caja resultado = service.reservarApertura(solicitud, 2L, "Cajero");

        assertEquals(EstadoCaja.APERTURA_EN_PROCESO, resultado.getEstado());
        assertEquals(0, resultado.getCuartosIniciales());
        assertEquals(0, resultado.getStockMinimo());
        comprobarMonto("0.00", resultado.getFondoInicial());
        verify(repository).saveAndFlush(any(Caja.class));
    }

    @Test
    void debeRechazarFondoInicialNegativo() {

        var solicitud = new AperturaCajaRequest(
                aperturaKey,
                new BigDecimal("-10.00"),
                10,
                2
        );

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.reservarApertura(
                        solicitud, 2L, "Cajero"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());

        verifyNoInteractions(repository, entityManager);
    }

    @Test
    void debeRechazarSegundaCajaDeVentasElMismoDia() {

        when(repository.existsByFechaAndTipo(PeruTime.hoy(), TipoCaja.VENTAS))
                .thenReturn(true);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.reservarApertura(
                        apertura(), 2L, "Cajero"
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(repository, never()).saveAndFlush(any(Caja.class));
    }

    @Test
    void debeReservarCajaDeCobranzaSinInventario() {
        var solicitud = new AperturaCajaRequest(aperturaKey, BigDecimal.ZERO, 0, 0,
                TipoCaja.COBRANZAS);
        Caja resultado = service.reservarApertura(solicitud, 2L, "Cajero");
        assertEquals(TipoCaja.COBRANZAS, resultado.getTipo());
        assertNull(resultado.getInventarioId());
        verify(repository, never()).existsByFechaAndTipo(any(), any());
        verify(repository).saveAndFlush(any(Caja.class));
    }

    @Test
    void noDebeRegistrarPollosEnCajaDeCobranza() {
        var solicitud = new AperturaCajaRequest(aperturaKey, BigDecimal.ZERO, 1, 0,
                TipoCaja.COBRANZAS);
        assertThrows(ResponseStatusException.class,
                () -> service.reservarApertura(solicitud, 2L, "Cajero"));
        verifyNoInteractions(repository, entityManager);
    }

    @Test
    void debeRechazarAperturaConCajaPendiente() {

        Caja pendiente = cajaAbierta();

        pendiente.setEstado(EstadoCaja.REQUIERE_REVISION);

        when(repository.findAllByEstadoInOrderByFechaDescIdDesc(anyList()))
                .thenReturn(List.of(pendiente));

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.reservarApertura(
                        apertura(), 2L, "Cajero"
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(repository, never()).saveAndFlush(any(Caja.class));
    }

    @Test
    void debeDevolverAperturaExistenteSinDuplicarla() {

        Caja existente = cajaAbierta();

        when(repository.findByAperturaOperationKey(aperturaKey))
                .thenReturn(Optional.of(existente));

        Caja resultado = service.reservarApertura(
                apertura(), 2L, "Cajero"
        );

        assertSame(existente, resultado);

        verify(repository, never()).saveAndFlush(any(Caja.class));
    }

    @Test
    void debeRechazarMismaClaveConDatosDiferentes() {

        Caja existente = cajaAbierta();

        when(repository.findByAperturaOperationKey(aperturaKey))
                .thenReturn(Optional.of(existente));

        var solicitud = new AperturaCajaRequest(
                aperturaKey,
                new BigDecimal("200.00"),
                10,
                2
        );

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.reservarApertura(
                        solicitud, 2L, "Cajero"
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(repository, never()).saveAndFlush(any(Caja.class));
    }

    @Test
    void debeConfirmarAperturaDeCaja() {

        Caja caja = cajaAbierta();

        caja.setEstado(EstadoCaja.APERTURA_EN_PROCESO);
        caja.setFechaApertura(null);

        Instant fecha = PeruTime.ahora();

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(caja));

        Caja resultado = service.confirmarApertura(
                1L,
                aperturaKey,
                10L,
                fecha
        );

        assertEquals(EstadoCaja.ABIERTA, resultado.getEstado());
        assertEquals(10L, resultado.getInventarioId());
        assertEquals(fecha, resultado.getFechaApertura());

        verify(repository).saveAndFlush(caja);
    }

    @Test
    void debeReservarCierreDeCaja() {

        Caja caja = cajaAbierta();

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(caja));

        Caja resultado = service.reservarCierre(
                1L, cierre(), 2L, "Cajero"
        );

        assertEquals(
                EstadoCaja.CIERRE_EN_PROCESO,
                resultado.getEstado()
        );

        assertEquals(cierreKey, resultado.getCierreOperationKey());
        assertEquals(2L, resultado.getUsuarioCierreId());

        comprobarMonto("185.00", resultado.getEfectivoContado());
        comprobarMonto("50.00", resultado.getYapeVerificado());

        verify(repository).saveAndFlush(caja);
    }

    @Test
    void debeReutilizarSolicitudDeCierre() {

        Caja caja = cajaAbierta();

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(caja));

        Caja primero = service.reservarCierre(
                1L, cierre(), 2L, "Cajero"
        );

        Caja segundo = service.reservarCierre(
                1L, cierre(), 2L, "Cajero"
        );

        assertSame(primero, segundo);

        verify(repository, times(1)).saveAndFlush(caja);
    }

    @Test
    void debeCerrarCajaAunqueExistanDeudas() {

        Caja caja = cajaAbierta();

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(caja));

        service.reservarCierre(
                1L, cierre(), 2L, "Cajero"
        );

        MovimientoCaja ingreso = new MovimientoCaja();
        ingreso.setTipo(TipoMovimientoCaja.INGRESO);
        ingreso.setMonto(new BigDecimal("20.00"));

        MovimientoCaja egreso = new MovimientoCaja();
        egreso.setTipo(TipoMovimientoCaja.EGRESO);
        egreso.setMonto(new BigDecimal("10.00"));

        when(movimientoRepository
                .findByCaja_IdOrderByFechaHoraAscIdAsc(1L))
                .thenReturn(List.of(ingreso, egreso));

        Instant ahora = PeruTime.ahora();

        JornadaVentaDTO jornada = new JornadaVentaDTO(
                1L,
                10L,
                caja.getFecha(),
                "CERRADA",
                aperturaKey,
                cierreKey,
                caja.getFechaApertura(),
                ahora,
                ahora,
                0L,
                3L,
                new BigDecimal("151.00"),
                new BigDecimal("75.00"),
                new BigDecimal("50.00"),
                new BigDecimal("26.00")
        );

        Caja resultado = service.confirmarCierre(
                1L, cierreKey, jornada, ahora
        );

        assertEquals(EstadoCaja.CERRADA, resultado.getEstado());
        assertNotNull(resultado.getFechaCierre());

        comprobarMonto("151.00", resultado.getTotalVentas());
        comprobarMonto("26.00", resultado.getTotalDeuda());
        comprobarMonto("185.00", resultado.getEfectivoEsperado());
        comprobarMonto("0.00", resultado.getDiferenciaEfectivo());
        comprobarMonto("0.00", resultado.getDiferenciaYape());
    }

    @Test
    void debeMarcarAperturaParaRevision() {

        Caja caja = cajaAbierta();

        caja.setEstado(EstadoCaja.APERTURA_EN_PROCESO);
        caja.setFechaApertura(null);

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(caja));

        service.marcarRevision(
                1L, aperturaKey, "Inventario no disponible"
        );

        assertEquals(
                EstadoCaja.REQUIERE_REVISION,
                caja.getEstado()
        );

        assertEquals(
                "Inventario no disponible",
                caja.getMensajeError()
        );

        verify(repository).saveAndFlush(caja);
    }
}
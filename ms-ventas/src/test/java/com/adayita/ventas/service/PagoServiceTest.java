package com.adayita.ventas.service;

import com.adayita.ventas.dto.RegistrarPagoRequest;
import com.adayita.ventas.dto.PagoResponse;
import com.adayita.ventas.mapper.PagoMapper;
import com.adayita.ventas.model.EstadoVenta;
import com.adayita.ventas.model.MetodoPago;
import com.adayita.ventas.model.Pago;
import com.adayita.ventas.model.Venta;
import com.adayita.ventas.repository.PagoRepository;
import com.adayita.ventas.repository.VentaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PagoServiceTest {

    private PagoRepository pagoRepository;
    private VentaRepository ventaRepository;
    private PagoMapper mapper;
    private PagoService service;
    private Venta venta;

    @BeforeEach
    void configurar() {

        pagoRepository = mock(PagoRepository.class);
        ventaRepository = mock(VentaRepository.class);
        mapper = mock(PagoMapper.class);

        EntityManager entityManager = mock(EntityManager.class);
        Query query = mock(Query.class);

        when(entityManager.createNativeQuery(anyString()))
                .thenReturn(query);

        when(query.setParameter(eq("clave"), anyLong()))
                .thenReturn(query);

        when(query.getSingleResult()).thenReturn(1);

        service = new PagoService(
                pagoRepository,
                ventaRepository,
                mapper,
                entityManager
        );

        venta = new Venta();

        ReflectionTestUtils.setField(venta, "id", 1L);

        venta.setClienteId(2L);
        venta.setTotal(new BigDecimal("100.00"));
        venta.setEstado(EstadoVenta.CONFIRMADA);

        when(ventaRepository.findLockedById(1L))
                .thenReturn(Optional.of(venta));

        when(pagoRepository.sumarPagosPorVenta(1L))
                .thenReturn(BigDecimal.ZERO);

        when(pagoRepository.saveAndFlush(any(Pago.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private RegistrarPagoRequest solicitud(
            String monto,
            MetodoPago metodo
    ) {
        return new RegistrarPagoRequest(
                UUID.randomUUID(),
                new BigDecimal(monto),
                metodo,
                null
        );
    }

    @Test
    void debeRegistrarPagoEfectivo() {

        service.registrarPago(
                1L,
                solicitud("50.00", MetodoPago.EFECTIVO),
                10L,
                "cajero"
        );

        verify(pagoRepository).saveAndFlush(
                argThat(pago ->
                        pago.getMetodoPago() == MetodoPago.EFECTIVO
                                && pago.getMonto().compareTo(
                                new BigDecimal("50.00")) == 0
                )
        );
    }

    @Test
    void debeRegistrarPagoYape() {

        service.registrarPago(
                1L,
                solicitud("30.00", MetodoPago.YAPE),
                10L,
                "cajero"
        );

        verify(pagoRepository).saveAndFlush(
                argThat(pago ->
                        pago.getMetodoPago() == MetodoPago.YAPE
                )
        );
    }

    @Test
    void debePermitirCompletarPagoParcial() {

        when(pagoRepository.sumarPagosPorVenta(1L))
                .thenReturn(new BigDecimal("60.00"));

        service.registrarPago(
                1L,
                solicitud("40.00", MetodoPago.EFECTIVO),
                10L,
                "cajero"
        );

        verify(pagoRepository).saveAndFlush(any(Pago.class));
    }

    @Test
    void debeRechazarPagoMayorALaDeuda() {

        when(pagoRepository.sumarPagosPorVenta(1L))
                .thenReturn(new BigDecimal("80.00"));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarPago(
                        1L,
                        solicitud("30.00", MetodoPago.YAPE),
                        10L,
                        "cajero"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());

        verify(pagoRepository, never())
                .saveAndFlush(any(Pago.class));
    }

    @Test
    void debeRechazarPagoEnVentaAnulada() {

        venta.setEstado(EstadoVenta.ANULADA);

        assertThrows(
                ResponseStatusException.class,
                () -> service.registrarPago(
                        1L,
                        solicitud("20.00", MetodoPago.EFECTIVO),
                        10L,
                        "cajero"
                )
        );

        verify(pagoRepository, never())
                .saveAndFlush(any(Pago.class));
    }

    @Test
    void noDebeDuplicarPagoConLaMismaClave() {

        RegistrarPagoRequest request =
                solicitud("50.00", MetodoPago.YAPE);

        Pago existente = new Pago();

        existente.setOperationKey(request.operationKey());
        existente.setVenta(venta);
        existente.setMonto(request.monto());
        existente.setMetodoPago(request.metodoPago());
        existente.setUsuarioId(10L);
        existente.setUsuarioNombre("cajero");

        when(pagoRepository.findByOperationKey(
                request.operationKey()))
                .thenReturn(Optional.of(existente));

        service.registrarPago(
                1L,
                request,
                10L,
                "cajero"
        );

        verify(pagoRepository, never())
                .saveAndFlush(any(Pago.class));
    }

    @Test
    void debeRechazarMismaClaveConMontoDiferente() {

        UUID clave = UUID.randomUUID();

        Pago existente = new Pago();

        existente.setOperationKey(clave);
        existente.setVenta(venta);
        existente.setMonto(new BigDecimal("50.00"));
        existente.setMetodoPago(MetodoPago.YAPE);
        existente.setUsuarioId(10L);

        when(pagoRepository.findByOperationKey(clave))
                .thenReturn(Optional.of(existente));

        RegistrarPagoRequest request =
                new RegistrarPagoRequest(
                        clave,
                        new BigDecimal("70.00"),
                        MetodoPago.YAPE,
                        null
                );

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.registrarPago(
                        1L,
                        request,
                        10L,
                        "cajero"
                )
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(pagoRepository, never())
                .saveAndFlush(any(Pago.class));
    }
}
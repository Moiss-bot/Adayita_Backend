package com.adayita.ventas.service;

import com.adayita.ventas.dto.AbrirJornadaRequest;
import com.adayita.ventas.model.*;
import com.adayita.ventas.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JornadaVentaSesionesTest {
    private JornadaVentaRepository jornadas;
    private JornadaAdmisionService admision;
    private JornadaVentaService service;

    @BeforeEach
    void configurar() {
        jornadas = mock(JornadaVentaRepository.class);
        admision = mock(JornadaAdmisionService.class);
        service = new JornadaVentaService(jornadas, mock(VentaRepository.class),
                mock(PagoRepository.class), mock(VentaOperacionRepository.class),
                admision, mock(PlatformTransactionManager.class));
        when(jornadas.saveAndFlush(any(JornadaVenta.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void permiteVariasJornadasDeCobranzaDeLaMismaFecha() {
        var apertura1 = new AbrirJornadaRequest(UUID.randomUUID(), 20L, null, PeruTime.hoy());
        var apertura2 = new AbrirJornadaRequest(UUID.randomUUID(), 21L, null, PeruTime.hoy());
        // El repositorio no devuelve activas: representa que la primera sesión ya cerró.
        assertNull(service.abrir(apertura1).inventarioId());
        assertNull(service.abrir(apertura2).inventarioId());
        verify(jornadas, never()).existsByFechaAndInventarioIdIsNotNull(any());
        verify(jornadas, times(2)).saveAndFlush(any(JornadaVenta.class));
        verify(admision, times(2)).bloquearJornada();
    }

    @Test
    void impideOtraCajaSiHayJornadaActiva() {
        var activa = new JornadaVenta();
        activa.setEstado(EstadoJornadaVenta.ABIERTA);
        when(jornadas.findAllByEstadoIn(anyList())).thenReturn(List.of(activa));
        var request = new AbrirJornadaRequest(UUID.randomUUID(), 22L, null, PeruTime.hoy());
        var error = assertThrows(ResponseStatusException.class, () -> service.abrir(request));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(jornadas, never()).saveAndFlush(any(JornadaVenta.class));
    }
}

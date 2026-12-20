package com.adayita.ventas.service;

import com.adayita.ventas.model.JornadaVenta;
import com.adayita.ventas.repository.VentaOperacionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VentaOperacionInsercionServiceTest {
    @Test
    void cajaDeCobranzaRechazaNuevoPedidoSinReservarOperacion() {
        var repo = mock(VentaOperacionRepository.class);
        var admision = mock(JornadaAdmisionService.class);
        var jornada = new JornadaVenta();
        jornada.setCajaId(2L);
        jornada.setInventarioId(null);
        when(admision.admitirNuevaOperacion()).thenReturn(jornada);
        var service = new VentaOperacionInsercionService(repo, admision);
        var ex = assertThrows(ResponseStatusException.class,
                () -> service.insertar(UUID.randomUUID(), "hash", 2L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verifyNoInteractions(repo);
    }
}

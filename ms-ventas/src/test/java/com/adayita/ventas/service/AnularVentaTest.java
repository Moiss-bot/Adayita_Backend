package com.adayita.ventas.service;

import com.adayita.ventas.client.ClienteClient;
import com.adayita.ventas.client.InventarioClient;
import com.adayita.ventas.client.ProductoClient;
import com.adayita.ventas.dto.AnularVentaRequest;
import com.adayita.ventas.mapper.VentaMapper;
import com.adayita.ventas.repository.PagoRepository;
import com.adayita.ventas.repository.VentaRepository;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnularVentaTest {

    @Test
    void noDebeModificarDatosSiAnulacionNoEstaImplementada() {

        VentaRepository ventaRepository =
                mock(VentaRepository.class);

        PagoRepository pagoRepository =
                mock(PagoRepository.class);

        ClienteClient clienteClient =
                mock(ClienteClient.class);

        ProductoClient productoClient =
                mock(ProductoClient.class);

        InventarioClient inventarioClient =
                mock(InventarioClient.class);

        VentaMapper mapper =
                mock(VentaMapper.class);

        VentaRequestHashService hashService =
                mock(VentaRequestHashService.class);

        VentaOperacionService operacionService =
                mock(VentaOperacionService.class);

        VentaPersistenciaService persistencia =
                mock(VentaPersistenciaService.class);

        InventarioReconciliacionService reconciliacion =
                mock(InventarioReconciliacionService.class);

        VentaServiceImpl service = new VentaServiceImpl(
                ventaRepository,
                pagoRepository,
                clienteClient,
                productoClient,
                inventarioClient,
                mapper,
                hashService,
                operacionService,
                persistencia,
                reconciliacion
        );

        AnularVentaRequest request =
                new AnularVentaRequest(
                        UUID.randomUUID(),
                        "Pedido cancelado",
                        true
                );

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.anularVenta(
                        1L,
                        request,
                        1L,
                        "admin",
                        "Bearer token-prueba"
                )
        );

        assertEquals(
                HttpStatus.NOT_IMPLEMENTED,
                error.getStatusCode()
        );

        verifyNoInteractions(
                ventaRepository,
                pagoRepository,
                inventarioClient,
                persistencia,
                reconciliacion
        );
    }
}
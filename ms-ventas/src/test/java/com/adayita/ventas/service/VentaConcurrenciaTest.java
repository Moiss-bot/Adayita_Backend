package com.adayita.ventas.service;

import com.adayita.ventas.model.EstadoVentaOperacion;
import com.adayita.ventas.model.VentaOperacion;
import com.adayita.ventas.repository.VentaOperacionRepository;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VentaConcurrenciaTest {

    @Test
    void dosSolicitudesNoDebenReservarDosVentas()
            throws Exception {

        VentaOperacionRepository repository =
                mock(VentaOperacionRepository.class);

        VentaOperacionInsercionService insercion =
                mock(VentaOperacionInsercionService.class);

        VentaOperacionService service =
                new VentaOperacionService(
                        repository,
                        insercion
                );

        UUID clave = UUID.randomUUID();
        String hash = "a".repeat(64);

        AtomicReference<VentaOperacion> almacen =
                new AtomicReference<>();

        AtomicInteger consultas = new AtomicInteger();

        CyclicBarrier barrera = new CyclicBarrier(2);

        when(repository.findByOperationKey(clave))
                .thenAnswer(invocation -> {

                    if (consultas.incrementAndGet() <= 2) {

                        barrera.await(5, TimeUnit.SECONDS);

                        return Optional.empty();
                    }

                    return Optional.ofNullable(almacen.get());
                });

        when(insercion.insertar(clave, hash, 1L))
                .thenAnswer(invocation -> {

                    VentaOperacion operacion =
                            new VentaOperacion();

                    operacion.setOperationKey(clave);
                    operacion.setRequestHash(hash);
                    operacion.setUsuarioId(1L);

                    operacion.setEstado(
                            EstadoVentaOperacion.EN_PROCESO
                    );

                    operacion.setInventarioOperationKey(
                            UUID.randomUUID()
                    );

                    if (!almacen.compareAndSet(
                            null,
                            operacion
                    )) {

                        throw new DataIntegrityViolationException(
                                "Clave duplicada"
                        );
                    }

                    return operacion;
                });

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {

            Future<ResultadoReservaVenta> solicitud1 =
                    executor.submit(
                            () -> service.reservarConResultado(
                                    clave,
                                    hash,
                                    1L
                            )
                    );

            Future<ResultadoReservaVenta> solicitud2 =
                    executor.submit(
                            () -> service.reservarConResultado(
                                    clave,
                                    hash,
                                    1L
                            )
                    );

            ResultadoReservaVenta primera =
                    solicitud1.get(10, TimeUnit.SECONDS);

            ResultadoReservaVenta segunda =
                    solicitud2.get(10, TimeUnit.SECONDS);

            assertNotEquals(
                    primera.nueva(),
                    segunda.nueva()
            );

            assertSame(
                    primera.operacion(),
                    segunda.operacion()
            );

            assertNotNull(almacen.get());

            verify(insercion, times(2))
                    .insertar(clave, hash, 1L);

        } finally {

            executor.shutdownNow();
        }
    }
}
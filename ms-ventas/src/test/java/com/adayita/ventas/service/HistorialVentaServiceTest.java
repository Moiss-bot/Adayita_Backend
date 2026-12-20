package com.adayita.ventas.service;

import com.adayita.ventas.mapper.VentaMapper;
import com.adayita.ventas.repository.PagoRepository;
import com.adayita.ventas.repository.VentaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HistorialVentaServiceTest {

    private VentaRepository repository;
    private PagoRepository pagoRepository;
    private VentaMapper mapper;
    private HistorialVentaService service;

    private final LocalDate desde =
            LocalDate.of(2026, 12, 1);

    private final LocalDate hasta =
            LocalDate.of(2026, 12, 31);

    @BeforeEach
    void configurar() {

        repository = mock(VentaRepository.class);
        pagoRepository = mock(PagoRepository.class);
        mapper = mock(VentaMapper.class);

        service = new HistorialVentaService(
                repository,
                pagoRepository,
                mapper
        );
    }

    @Test
    void debeRechazarRangoDeFechasInvertido() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarHistorial(
                        hasta,
                        desde,
                        null,
                        null,
                        null,
                        null,
                        null,
                        0,
                        10
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode()
        );

        verifyNoInteractions(repository, pagoRepository, mapper);
    }

    @Test
    void debeRechazarPaginaNegativa() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarHistorial(
                        desde,
                        hasta,
                        null,
                        null,
                        null,
                        null,
                        null,
                        -1,
                        10
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode()
        );

        verifyNoInteractions(repository, pagoRepository, mapper);
    }

    @Test
    void debeRechazarTamanoDePaginaCero() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarHistorial(
                        desde,
                        hasta,
                        null,
                        null,
                        null,
                        null,
                        null,
                        0,
                        0
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode()
        );

        verifyNoInteractions(repository, pagoRepository, mapper);
    }

    @Test
    void debeRechazarTamanoDePaginaNegativo() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarHistorial(
                        desde,
                        hasta,
                        null,
                        null,
                        null,
                        null,
                        null,
                        0,
                        -5
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode()
        );

        verifyNoInteractions(repository, pagoRepository, mapper);
    }

    @Test
    void debeRechazarTamanoSuperiorACien() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarHistorial(
                        desde,
                        hasta,
                        null,
                        null,
                        null,
                        null,
                        null,
                        0,
                        101
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode()
        );

        verifyNoInteractions(repository, pagoRepository, mapper);
    }

    @Test
    void debeRechazarPeriodoDeCeroDias() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarPorPeriodo(
                        0,
                        0,
                        10
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode()
        );

        verifyNoInteractions(repository, pagoRepository, mapper);
    }

    @Test
    void debeRechazarPeriodoNoPermitido() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarPorPeriodo(
                        20,
                        0,
                        10
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode()
        );

        verifyNoInteractions(repository, pagoRepository, mapper);
    }

    @Test
    void debeRechazarPeriodoSuperiorATreintaDias() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.consultarPorPeriodo(
                        31,
                        0,
                        10
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode()
        );

        verifyNoInteractions(repository, pagoRepository, mapper);
    }
}
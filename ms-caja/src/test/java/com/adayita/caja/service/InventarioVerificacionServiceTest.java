package com.adayita.caja.service;

import com.adayita.caja.dto.InventarioDTO;
import com.adayita.caja.dto.InventarioOperacionDTO;
import com.adayita.caja.model.Caja;
import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.PeruTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InventarioVerificacionServiceTest {

    private InventarioVerificacionService service;

    private final UUID aperturaKey = UUID.randomUUID();
    private final UUID cierreKey = UUID.randomUUID();

    private Caja caja;
    private Instant ahora;

    @BeforeEach
    void configurar() {

        service = new InventarioVerificacionService();

        ahora = PeruTime.ahora();

        caja = new Caja();

        caja.setFecha(
                ahora.atZone(PeruTime.ZONE).toLocalDate()
        );

        caja.setInventarioId(10L);
        caja.setAperturaOperationKey(aperturaKey);
        caja.setCierreOperationKey(cierreKey);

        caja.setCuartosIniciales(40);
        caja.setStockMinimo(8);

        caja.setUsuarioAperturaId(2L);
        caja.setUsuarioCierreId(3L);

        caja.setEstado(EstadoCaja.ABIERTA);
    }

    private InventarioDTO inventarioAbierto() {

        return new InventarioDTO(
                10L,
                caja.getFecha(),
                40,
                40,
                10,
                0,
                8,
                false,
                false,
                "ABIERTO",
                2L,
                null,
                ahora,
                null
        );
    }

    private InventarioDTO inventarioCerrado() {

        return new InventarioDTO(
                10L,
                caja.getFecha(),
                40,
                11,
                2,
                3,
                8,
                false,
                false,
                "CERRADO",
                2L,
                3L,
                ahora,
                ahora
        );
    }

    private InventarioOperacionDTO movimientoApertura(
            UUID clave,
            Long usuarioId,
            Integer cantidad
    ) {

        return new InventarioOperacionDTO(
                1L,
                10L,
                clave,
                null,
                null,
                "INICIAL",
                cantidad,
                0,
                cantidad,
                null,
                usuarioId,
                ahora
        );
    }

    private InventarioOperacionDTO movimientoCierre(
            UUID clave,
            Long usuarioId,
            Integer anterior,
            Integer nuevo
    ) {

        return new InventarioOperacionDTO(
                2L,
                10L,
                clave,
                null,
                null,
                "CIERRE",
                0,
                anterior,
                nuevo,
                null,
                usuarioId,
                ahora
        );
    }

    @Test
    void debeAceptarAperturaCorrecta() {

        assertDoesNotThrow(() ->
                service.validarApertura(
                        caja,
                        movimientoApertura(aperturaKey, 2L, 40),
                        inventarioAbierto()
                )
        );
    }

    @Test
    void debeRechazarClaveDeAperturaDiferente() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarApertura(
                        caja,
                        movimientoApertura(UUID.randomUUID(), 2L, 40),
                        inventarioAbierto()
                )
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void debeRechazarAperturaDeOtroTrabajador() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarApertura(
                        caja,
                        movimientoApertura(aperturaKey, 99L, 40),
                        inventarioAbierto()
                )
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void debeRechazarCantidadInicialIncorrecta() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarApertura(
                        caja,
                        movimientoApertura(aperturaKey, 2L, 36),
                        inventarioAbierto()
                )
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void debeRechazarAperturaSinRespuesta() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarApertura(
                        caja,
                        null,
                        inventarioAbierto()
                )
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void debeRechazarInventarioInexistente() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarApertura(
                        caja,
                        movimientoApertura(aperturaKey, 2L, 40),
                        null
                )
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void debeAceptarCierreConPollosRestantes() {

        assertDoesNotThrow(() ->
                service.validarCierre(
                        caja,
                        movimientoCierre(cierreKey, 3L, 11, 11),
                        inventarioCerrado()
                )
        );
    }

    @Test
    void debeRechazarCierreConClaveDiferente() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarCierre(
                        caja,
                        movimientoCierre(
                                UUID.randomUUID(), 3L, 11, 11
                        ),
                        inventarioCerrado()
                )
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void debeRechazarCierreDeOtroTrabajador() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarCierre(
                        caja,
                        movimientoCierre(cierreKey, 99L, 11, 11),
                        inventarioCerrado()
                )
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void debeImpedirQueElCierreModifiqueElStock() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarCierre(
                        caja,
                        movimientoCierre(cierreKey, 3L, 11, 0),
                        inventarioCerrado()
                )
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void debeRechazarStockFinalInconsistente() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarCierre(
                        caja,
                        movimientoCierre(cierreKey, 3L, 12, 12),
                        inventarioCerrado()
                )
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }

    @Test
    void debeRechazarInventarioQueContinuaAbierto() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> service.validarCierre(
                        caja,
                        movimientoCierre(cierreKey, 3L, 11, 11),
                        inventarioAbierto()
                )
        );

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
    }
}
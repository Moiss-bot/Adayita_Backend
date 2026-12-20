package com.adayita.inventario.controller;

import com.adayita.inventario.dto.InventarioInicialRequest;
import com.adayita.inventario.dto.ProduccionAdicionalRequest;
import com.adayita.inventario.exception.ApiExceptionHandler;
import com.adayita.inventario.service.InventarioService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class InventarioControllerTest {

    @Mock
    private InventarioService service;

    private MockMvc mockMvc;

    private UsernamePasswordAuthenticationToken trabajador;

    @BeforeEach
    void setUp() {

        InventarioController controller =
                new InventarioController(service);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        trabajador = new UsernamePasswordAuthenticationToken(
                2L,
                null,
                List.of(
                        new SimpleGrantedAuthority("ROLE_CAJERO")
                )
        );
    }

    @Test
    void debeRegistrarInventarioInicial() throws Exception {

        String json = """
                {
                    "operationKey": "%s",
                    "cantidadPollos": 10,
                    "stockMinimoPollos": 2
                }
                """.formatted(UUID.randomUUID());

        mockMvc.perform(
                        post("/api/inventario/inicial")
                                .principal(trabajador)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isCreated());

        verify(service).registrarInicial(
                any(InventarioInicialRequest.class),
                eq(2L)
        );
    }

    @Test
    void debeRechazarCantidadInicialNegativa() throws Exception {

        String json = """
                {
                    "operationKey": "%s",
                    "cantidadPollos": -10
                }
                """.formatted(UUID.randomUUID());

        mockMvc.perform(
                        post("/api/inventario/inicial")
                                .principal(trabajador)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void debeAceptarCantidadInicialCero() throws Exception {

        String json = """
                {
                    "operationKey": "%s",
                    "cantidadPollos": 0
                }
                """.formatted(UUID.randomUUID());

        mockMvc.perform(
                        post("/api/inventario/inicial")
                                .principal(trabajador)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isCreated());

        verify(service).registrarInicial(
                argThat(request -> request.cantidadPollos() == 0),
                eq(2L)
        );
    }

    @Test
    void debeRechazarOperacionSinClaveIdempotente() throws Exception {

        String json = """
                {
                    "cantidadPollos": 10
                }
                """;

        mockMvc.perform(
                        post("/api/inventario/inicial")
                                .principal(trabajador)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void debeAgregarProduccionAdicional() throws Exception {

        String json = """
                {
                    "operationKey": "%s",
                    "cantidadPollos": 5,
                    "motivo": "Producción adicional"
                }
                """.formatted(UUID.randomUUID());

        mockMvc.perform(
                        post("/api/inventario/1/produccion")
                                .principal(trabajador)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isOk());

        verify(service).agregarProduccion(
                eq(1L),
                any(ProduccionAdicionalRequest.class),
                eq(2L)
        );
    }

    @Test
    void debeRechazarAperturaSinTrabajador() throws Exception {

        String json = """
                {
                    "operationKey": "%s",
                    "cantidadPollos": 10
                }
                """.formatted(UUID.randomUUID());

        mockMvc.perform(
                        post("/api/inventario/inicial")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }
}
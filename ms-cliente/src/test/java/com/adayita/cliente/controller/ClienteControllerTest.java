package com.adayita.cliente.controller;

import com.adayita.cliente.dto.ClienteRequest;
import com.adayita.cliente.dto.ClienteResponse;
import com.adayita.cliente.exception.ApiExceptionHandler;
import com.adayita.cliente.service.ClienteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ClienteControllerTest {

    private MockMvc mockMvc;
    private ClienteService service;

    @BeforeEach
    void configurar() {

        service = mock(ClienteService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(new ClienteController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    private ClienteResponse crearRespuesta(boolean activo) {

        return new ClienteResponse(
                1L,
                "Juan",
                "Pérez",
                "987654321",
                activo,
                Instant.parse("2026-12-18T15:00:00Z")
        );
    }

    @Test
    void debeListarClientesActivos() throws Exception {

        when(service.listarClientes(null))
                .thenReturn(List.of(crearRespuesta(true)));

        mockMvc.perform(get("/api/clientes"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Juan"))
                .andExpect(jsonPath("$[0].activo").value(true));

        verify(service).listarClientes(null);
    }

    @Test
    void debeBuscarClientes() throws Exception {

        when(service.listarClientes("Juan"))
                .thenReturn(List.of(crearRespuesta(true)));

        mockMvc.perform(get("/api/clientes")
                        .param("q", "Juan"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Juan"));

        verify(service).listarClientes("Juan");
    }

    @Test
    void debeListarClientesInactivos() throws Exception {

        when(service.listarClientesInactivos())
                .thenReturn(List.of(crearRespuesta(false)));

        mockMvc.perform(get("/api/clientes/inactivos"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].activo").value(false));

        verify(service).listarClientesInactivos();
    }

    @Test
    void debeObtenerClientePorId() throws Exception {

        when(service.obtenerCliente(1L))
                .thenReturn(crearRespuesta(true));

        mockMvc.perform(get("/api/clientes/1"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Juan"))
                .andExpect(jsonPath("$.apellido").value("Pérez"));
    }

    @Test
    void debeRetornar404SiClienteNoExiste() throws Exception {

        when(service.obtenerCliente(99L))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente activo no encontrado"
                ));

        mockMvc.perform(get("/api/clientes/99"))

                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Cliente activo no encontrado"));
    }

    @Test
    void debeRegistrarCliente() throws Exception {

        when(service.crearCliente(any(ClienteRequest.class)))
                .thenReturn(crearRespuesta(true));

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "Juan",
                                    "apellido": "Pérez",
                                    "telefono": "987654321"
                                }
                                """))

                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.activo").value(true));

        verify(service).crearCliente(
                new ClienteRequest(
                        "Juan",
                        "Pérez",
                        "987654321"
                )
        );
    }

    @Test
    void debeRegistrarClienteSinTelefono() throws Exception {

        ClienteResponse respuesta = new ClienteResponse(
                1L,
                "Juan",
                "Pérez",
                null,
                true,
                Instant.now()
        );

        when(service.crearCliente(any(ClienteRequest.class)))
                .thenReturn(respuesta);

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "Juan",
                                    "apellido": "Pérez"
                                }
                                """))

                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Juan"))
                .andExpect(jsonPath("$.telefono").doesNotExist());

        verify(service).crearCliente(
                new ClienteRequest("Juan", "Pérez", null)
        );
    }

    @Test
    void debeRechazarClienteSinNombre() throws Exception {

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "",
                                    "apellido": "Pérez"
                                }
                                """))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("El nombre es obligatorio"));

        verifyNoInteractions(service);
    }

    @Test
    void debeRechazarClienteSinApellido() throws Exception {

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "Juan",
                                    "apellido": ""
                                }
                                """))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("El apellido es obligatorio"));

        verifyNoInteractions(service);
    }

    @Test
    void debeRechazarTelefonoDemasiadoLargo() throws Exception {

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "Juan",
                                    "apellido": "Pérez",
                                    "telefono": "%s"
                                }
                                """.formatted("9".repeat(31))))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("El teléfono no debe superar los 30 caracteres"));

        verifyNoInteractions(service);
    }

    @Test
    void debeActualizarCliente() throws Exception {

        ClienteResponse respuesta = new ClienteResponse(
                1L,
                "Juan Carlos",
                "Pérez",
                "999888777",
                true,
                Instant.now()
        );

        when(service.actualizarCliente(
                eq(1L),
                any(ClienteRequest.class)
        )).thenReturn(respuesta);

        mockMvc.perform(put("/api/clientes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "Juan Carlos",
                                    "apellido": "Pérez",
                                    "telefono": "999888777"
                                }
                                """))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Juan Carlos"))
                .andExpect(jsonPath("$.telefono").value("999888777"));

        verify(service).actualizarCliente(
                1L,
                new ClienteRequest(
                        "Juan Carlos",
                        "Pérez",
                        "999888777"
                )
        );
    }

    @Test
    void debeDesactivarCliente() throws Exception {

        mockMvc.perform(delete("/api/clientes/1"))

                .andExpect(status().isNoContent());

        verify(service).eliminarCliente(1L);
    }

    @Test
    void debeReactivarCliente() throws Exception {

        when(service.reactivarCliente(1L))
                .thenReturn(crearRespuesta(true));

        mockMvc.perform(patch("/api/clientes/1/reactivar"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.activo").value(true));

        verify(service).reactivarCliente(1L);
    }

    @Test
    void debeBuscarCoincidencias() throws Exception {

        when(service.buscarCoincidencias("Juan", "Pérez"))
                .thenReturn(List.of(crearRespuesta(true)));

        mockMvc.perform(get("/api/clientes/coincidencias")
                        .param("nombre", "Juan")
                        .param("apellido", "Pérez"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Juan"));

        verify(service).buscarCoincidencias("Juan", "Pérez");
    }

    @Test
    void debeRechazarCoincidenciasSinParametro() throws Exception {

        mockMvc.perform(get("/api/clientes/coincidencias")
                        .param("nombre", "Juan"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(service);
    }

    @Test
    void debeRechazarJsonIncorrecto() throws Exception {

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("El cuerpo de la solicitud contiene datos inválidos"));

        verifyNoInteractions(service);
    }

    @Test
    void debeRetornarConflictoAlActualizarClienteInactivo()
            throws Exception {

        when(service.actualizarCliente(
                eq(1L),
                any(ClienteRequest.class)
        )).thenThrow(new ResponseStatusException(
                HttpStatus.CONFLICT,
                "No se puede actualizar un cliente desactivado"
        ));

        mockMvc.perform(put("/api/clientes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "Juan",
                                    "apellido": "Pérez"
                                }
                                """))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}
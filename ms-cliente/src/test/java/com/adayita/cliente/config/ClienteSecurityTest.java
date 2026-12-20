package com.adayita.cliente.config;

import com.adayita.cliente.controller.ClienteController;
import com.adayita.cliente.dto.ClienteRequest;
import com.adayita.cliente.dto.ClienteResponse;
import com.adayita.cliente.exception.ApiExceptionHandler;
import com.adayita.cliente.service.ClienteService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(
        classes = ClienteSecurityTest.TestConfig.class
)
class ClienteSecurityTest {

    private static final String SECRET =
            "AdayitaClaveExclusivaParaPruebasUnitariasJWT2026".repeat(2);

    private static final String CLIENTE_JSON = """
            {
                "nombre": "Juan",
                "apellido": "Pérez",
                "telefono": "987654321"
            }
            """;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ClienteService service;

    private MockMvc mockMvc;

    @Configuration
    @EnableWebMvc
    @Import({
            SecurityConfig.class,
            ClienteController.class,
            ApiExceptionHandler.class
    })
    static class TestConfig {

        @Bean
        public AccessFilter accessFilter() {
            return new AccessFilter(SECRET);
        }

        @Bean
        public ClienteService clienteService() {
            return mock(ClienteService.class);
        }
    }

    @BeforeEach
    void configurar() {

        reset(service);

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        when(service.listarClientes(nullable(String.class)))
                .thenReturn(List.of(crearRespuesta(true)));

        when(service.listarClientesInactivos())
                .thenReturn(List.of(crearRespuesta(false)));

        when(service.obtenerCliente(1L))
                .thenReturn(crearRespuesta(true));

        when(service.crearCliente(any(ClienteRequest.class)))
                .thenReturn(crearRespuesta(true));

        when(service.actualizarCliente(
                eq(1L),
                any(ClienteRequest.class)
        )).thenReturn(crearRespuesta(true));

        when(service.reactivarCliente(1L))
                .thenReturn(crearRespuesta(true));

        when(service.buscarCoincidencias("Juan", "Pérez"))
                .thenReturn(List.of(crearRespuesta(true)));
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

    private String generarToken(String role) {

        SecretKey key = Keys.hmacShaKeyFor(
                SECRET.getBytes(StandardCharsets.UTF_8)
        );

        return Jwts.builder()
                .subject("trabajador")
                .claim("role", role)
                .claim("uid", 1L)
                .claim("sv", 0L)
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(
                        Instant.now().plusSeconds(3600)
                ))
                .signWith(key)
                .compact();
    }

    private String adminToken() {
        return "Bearer " + generarToken("ROLE_ADMIN");
    }

    private String cajeroToken() {
        return "Bearer " + generarToken("ROLE_CAJERO");
    }

    // ==========================================
    // AUTENTICACIÓN
    // ==========================================

    @Test
    void debeRechazarSolicitudSinToken() throws Exception {

        mockMvc.perform(get("/api/clientes"))

                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(service);
    }

    @Test
    void debeRechazarTokenInvalido() throws Exception {

        mockMvc.perform(get("/api/clientes")
                        .header(
                                "Authorization",
                                "Bearer token-invalido"
                        ))

                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    void debeRechazarRolVendedor() throws Exception {

        mockMvc.perform(get("/api/clientes")
                        .header(
                                "Authorization",
                                "Bearer " +
                                        generarToken("ROLE_VENDEDOR")
                        ))

                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    // ==========================================
    // PERMISOS ADMIN
    // ==========================================

    @Test
    void adminPuedeListarClientes() throws Exception {

        mockMvc.perform(get("/api/clientes")
                        .header("Authorization", adminToken()))

                .andExpect(status().isOk());

        verify(service).listarClientes(null);
    }

    @Test
    void adminPuedeConsultarCliente() throws Exception {

        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", adminToken()))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void adminPuedeRegistrarCliente() throws Exception {

        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CLIENTE_JSON))

                .andExpect(status().isCreated());

        verify(service).crearCliente(any(ClienteRequest.class));
    }

    @Test
    void adminPuedeActualizarCliente() throws Exception {

        mockMvc.perform(put("/api/clientes/1")
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CLIENTE_JSON))

                .andExpect(status().isOk());

        verify(service).actualizarCliente(
                eq(1L),
                any(ClienteRequest.class)
        );
    }

    @Test
    void adminPuedeDesactivarCliente() throws Exception {

        mockMvc.perform(delete("/api/clientes/1")
                        .header("Authorization", adminToken()))

                .andExpect(status().isNoContent());

        verify(service).eliminarCliente(1L);
    }

    @Test
    void adminPuedeListarClientesInactivos() throws Exception {

        mockMvc.perform(get("/api/clientes/inactivos")
                        .header("Authorization", adminToken()))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].activo").value(false));

        verify(service).listarClientesInactivos();
    }

    @Test
    void adminPuedeReactivarCliente() throws Exception {

        mockMvc.perform(patch("/api/clientes/1/reactivar")
                        .header("Authorization", adminToken()))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));

        verify(service).reactivarCliente(1L);
    }

    @Test
    void adminPuedeBuscarCoincidencias() throws Exception {

        mockMvc.perform(get("/api/clientes/coincidencias")
                        .header("Authorization", adminToken())
                        .param("nombre", "Juan")
                        .param("apellido", "Pérez"))

                .andExpect(status().isOk());

        verify(service).buscarCoincidencias("Juan", "Pérez");
    }

    // ==========================================
    // PERMISOS CAJERO
    // ==========================================

    @Test
    void cajeroPuedeListarClientes() throws Exception {

        mockMvc.perform(get("/api/clientes")
                        .header("Authorization", cajeroToken()))

                .andExpect(status().isOk());

        verify(service).listarClientes(null);
    }

    @Test
    void cajeroPuedeBuscarClientes() throws Exception {

        mockMvc.perform(get("/api/clientes")
                        .header("Authorization", cajeroToken())
                        .param("q", "Juan"))

                .andExpect(status().isOk());

        verify(service).listarClientes("Juan");
    }

    @Test
    void cajeroPuedeConsultarCliente() throws Exception {

        mockMvc.perform(get("/api/clientes/1")
                        .header("Authorization", cajeroToken()))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void cajeroPuedeRegistrarCliente() throws Exception {

        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", cajeroToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CLIENTE_JSON))

                .andExpect(status().isCreated());

        verify(service).crearCliente(any(ClienteRequest.class));
    }

    @Test
    void cajeroPuedeActualizarCliente() throws Exception {

        mockMvc.perform(put("/api/clientes/1")
                        .header("Authorization", cajeroToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CLIENTE_JSON))

                .andExpect(status().isOk());

        verify(service).actualizarCliente(
                eq(1L),
                any(ClienteRequest.class)
        );
    }

    @Test
    void cajeroPuedeBuscarCoincidencias() throws Exception {

        mockMvc.perform(get("/api/clientes/coincidencias")
                        .header("Authorization", cajeroToken())
                        .param("nombre", "Juan")
                        .param("apellido", "Pérez"))

                .andExpect(status().isOk());

        verify(service).buscarCoincidencias("Juan", "Pérez");
    }

    @Test
    void cajeroNoPuedeDesactivarCliente() throws Exception {

        mockMvc.perform(delete("/api/clientes/1")
                        .header("Authorization", cajeroToken()))

                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(service, never()).eliminarCliente(anyLong());
    }

    @Test
    void cajeroNoPuedeListarClientesInactivos() throws Exception {

        mockMvc.perform(get("/api/clientes/inactivos")
                        .header("Authorization", cajeroToken()))

                .andExpect(status().isForbidden());

        verify(service, never()).listarClientesInactivos();
    }

    @Test
    void cajeroNoPuedeReactivarCliente() throws Exception {

        mockMvc.perform(patch("/api/clientes/1/reactivar")
                        .header("Authorization", cajeroToken()))

                .andExpect(status().isForbidden());

        verify(service, never()).reactivarCliente(anyLong());
    }

    // ==========================================
    // RUTAS NO AUTORIZADAS
    // ==========================================

    @Test
    void debeBloquearRutaInternaNoAutorizada() throws Exception {

        mockMvc.perform(get("/internal/clientes/1")
                        .header("Authorization", adminToken()))

                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void debePermitirSolicitudesOptions() throws Exception {

        mockMvc.perform(options("/api/clientes"))

                .andExpect(status().isOk());

        verifyNoInteractions(service);
    }
}
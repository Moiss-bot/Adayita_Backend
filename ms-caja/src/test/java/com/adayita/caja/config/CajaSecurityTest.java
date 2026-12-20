package com.adayita.caja.config;

import com.adayita.caja.controller.CajaController;
import com.adayita.caja.controller.MovimientoCajaController;
import com.adayita.caja.dto.AperturaCajaRequest;
import com.adayita.caja.dto.CajaResponse;
import com.adayita.caja.service.CajaService;
import com.adayita.caja.service.MovimientoCajaService;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet.setup
        .SecurityMockMvcConfigurers.springSecurity;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

@SpringJUnitWebConfig(
        classes = CajaSecurityTest.TestConfig.class
)
@TestPropertySource(properties = {
        "jwt.secret=caja-clave-exclusiva-para-pruebas-unitarias-2026",
        "springdoc.swagger-ui.enabled=true"
})
class CajaSecurityTest {

    private static final String SECRET =
            "caja-clave-exclusiva-para-pruebas-unitarias-2026";

    private static final String SECRET_INCORRECTO =
            "otra-clave-diferente-para-pruebas-de-seguridad-2026";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CajaService cajaService;

    @Autowired
    private MovimientoCajaService movimientoService;

    private MockMvc mvc;

    // CONTEXTO DE PRUEBA AISLADO

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({
            SecurityConfig.class,
            AccessFilter.class
    })
    static class TestConfig {

        @Bean
        ObjectMapper objectMapper() {

            return new ObjectMapper()
                    .findAndRegisterModules();
        }

        @Bean
        CajaService cajaService() {

            return mock(CajaService.class);
        }

        @Bean
        MovimientoCajaService movimientoCajaService() {

            return mock(MovimientoCajaService.class);
        }

        @Bean
        CajaController cajaController(
                CajaService service
        ) {

            return new CajaController(service);
        }

        @Bean
        MovimientoCajaController movimientoCajaController(
                MovimientoCajaService service,
                CajaService cajaService
        ) {

            return new MovimientoCajaController(
                    service,
                    cajaService
            );
        }
    }

    @BeforeEach
    void configurar() {

        reset(cajaService, movimientoService);

        mvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    // GENERAR JWT DE PRUEBA

    private String token(
            String usuario,
            String rol,
            Long usuarioId,
            Long versionSesion,
            Instant vencimiento,
            String secreto
    ) {

        var builder = Jwts.builder()

                .subject(usuario)

                .claim("role", rol)

                .claim("uid", usuarioId)

                .claim("sv", versionSesion)

                .issuedAt(Date.from(Instant.now()));

        if (vencimiento != null) {

            builder.expiration(
                    Date.from(vencimiento)
            );
        }

        return "Bearer " + builder

                .signWith(
                        Keys.hmacShaKeyFor(
                                secreto.getBytes(
                                        StandardCharsets.UTF_8
                                )
                        )
                )

                .compact();
    }

    private String tokenValido(String rol) {

        return token(
                "trabajador",
                rol,
                2L,
                1L,
                Instant.now().plusSeconds(600),
                SECRET
        );
    }

    // VALIDACIONES DE AUTENTICACION

    @Test
    void debeRechazarSolicitudSinToken() throws Exception {

        mvc.perform(
                        get("/api/caja/actual")
                )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(cajaService, movimientoService);
    }

    @Test
    void debeRechazarTokenMalformado() throws Exception {

        mvc.perform(
                        get("/api/caja/actual")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer token-invalido"
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeRechazarTokenVencido() throws Exception {

        String jwt = token(
                "trabajador",
                "ROLE_CAJERO",
                2L,
                1L,
                Instant.now().minusSeconds(60),
                SECRET
        );

        mvc.perform(
                        get("/api/caja/actual")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        jwt
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeRechazarTokenConFirmaIncorrecta() throws Exception {

        String jwt = token(
                "trabajador",
                "ROLE_ADMIN",
                2L,
                1L,
                Instant.now().plusSeconds(600),
                SECRET_INCORRECTO
        );

        mvc.perform(
                        get("/api/caja/actual")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        jwt
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeRechazarTokenSinVencimiento() throws Exception {

        String jwt = token(
                "trabajador",
                "ROLE_ADMIN",
                2L,
                1L,
                null,
                SECRET
        );

        mvc.perform(
                        get("/api/caja/actual")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        jwt
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeRechazarTokenSinUsuarioId() throws Exception {

        String jwt = token(
                "trabajador",
                "ROLE_CAJERO",
                null,
                1L,
                Instant.now().plusSeconds(600),
                SECRET
        );

        mvc.perform(
                        get("/api/caja/actual")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        jwt
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeRechazarIdentificadorDeUsuarioInvalido()
            throws Exception {

        String jwt = token(
                "trabajador",
                "ROLE_CAJERO",
                0L,
                1L,
                Instant.now().plusSeconds(600),
                SECRET
        );

        mvc.perform(
                        get("/api/caja/actual")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        jwt
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeRechazarTokenSinVersionSesion() throws Exception {

        String jwt = token(
                "trabajador",
                "ROLE_CAJERO",
                2L,
                null,
                Instant.now().plusSeconds(600),
                SECRET
        );

        mvc.perform(
                        get("/api/caja/actual")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        jwt
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeRechazarRolNoPermitido() throws Exception {

        mvc.perform(
                        get("/api/caja/actual")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_VENDEDOR")
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(cajaService);
    }

    // PERMISOS DE ADMINISTRADOR Y CAJERO

    @Test
    void debePermitirAdministradorConsultarCajaActual()
            throws Exception {

        mvc.perform(
                        get("/api/caja/actual")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_ADMIN")
                                )
                )
                .andExpect(status().isOk());

        verify(cajaService).obtenerActual();
    }

    @Test
    void debePermitirCajeroConsultarCajaActual()
            throws Exception {

        mvc.perform(
                        get("/api/caja/actual")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_CAJERO")
                                )
                )
                .andExpect(status().isOk());

        verify(cajaService).obtenerActual();
    }

    @Test
    void debePermitirAdministradorConsultarHistorial()
            throws Exception {

        when(cajaService.listarCajas(null, null))
                .thenReturn(List.of());

        mvc.perform(
                        get("/api/caja")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_ADMIN")
                                )
                )
                .andExpect(status().isOk());

        verify(cajaService).listarCajas(null, null);
    }

    @Test
    void debeImpedirCajeroConsultarHistorial()
            throws Exception {

        mvc.perform(
                        get("/api/caja")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_CAJERO")
                                )
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeImpedirCajeroConsultarCajaPorId()
            throws Exception {

        mvc.perform(
                        get("/api/caja/1")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_CAJERO")
                                )
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeImpedirCajeroConsultarCajaPorFecha()
            throws Exception {

        mvc.perform(
                        get("/api/caja/fecha/2026-12-19")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_CAJERO")
                                )
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debePermitirAdministradorConsultarCajaPorId()
            throws Exception {

        mvc.perform(
                        get("/api/caja/1")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_ADMIN")
                                )
                )
                .andExpect(status().isOk());

        verify(cajaService).obtenerPorId(1L);
    }

    // APERTURA Y CIERRE

    @Test
    void debePermitirCajeroAbrirCajaConSuIdentidadJwt()
            throws Exception {

        UUID operationKey = UUID.randomUUID();

        String jwt = tokenValido("ROLE_CAJERO");

        String json = """
                {
                    "operationKey": "%s",
                    "fondoInicial": 100.00,
                    "cantidadPollos": 10,
                    "stockMinimoPollos": 2
                }
                """.formatted(operationKey);

        mvc.perform(
                        post("/api/caja/apertura")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        jwt
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isCreated());

        verify(cajaService).abrirCaja(
                eq(new AperturaCajaRequest(
                        operationKey,
                        new BigDecimal("100.00"),
                        10,
                        2
                )),
                eq(2L),
                eq("trabajador"),
                eq(jwt)
        );
    }

    @Test
    void debePermitirCajeroCerrarCaja()
            throws Exception {

        UUID operationKey = UUID.randomUUID();

        String jwt = tokenValido("ROLE_CAJERO");

        String json = """
                {
                    "operationKey": "%s",
                    "efectivoContado": 150.00,
                    "yapeVerificado": 50.00,
                    "observacion": "Cierre normal"
                }
                """.formatted(operationKey);

        mvc.perform(
                        post("/api/caja/1/cierre")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        jwt
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isOk());

        verify(cajaService).cerrarCaja(
                eq(1L),
                any(),
                eq(2L),
                eq("trabajador"),
                eq(jwt)
        );
    }

    // ACCESO A RESUMEN

    @Test
    void debePermitirCajeroConsultarResumenActual()
            throws Exception {

        CajaResponse actual = mock(CajaResponse.class);

        when(actual.id()).thenReturn(1L);

        when(cajaService.obtenerActual())
                .thenReturn(actual);

        String jwt = tokenValido("ROLE_CAJERO");

        mvc.perform(
                        get("/api/caja/1/resumen")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        jwt
                                )
                )
                .andExpect(status().isOk());

        verify(cajaService).consultarResumen(1L, jwt);
    }

    @Test
    void debeImpedirCajeroConsultarResumenHistorico()
            throws Exception {

        CajaResponse actual = mock(CajaResponse.class);

        when(actual.id()).thenReturn(1L);

        when(cajaService.obtenerActual())
                .thenReturn(actual);

        mvc.perform(
                        get("/api/caja/99/resumen")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_CAJERO")
                                )
                )
                .andExpect(status().isForbidden());

        verify(cajaService, never()).consultarResumen(
                anyLong(), anyString()
        );
    }

    @Test
    void debePermitirAdministradorConsultarResumenHistorico()
            throws Exception {

        String jwt = tokenValido("ROLE_ADMIN");

        mvc.perform(
                        get("/api/caja/99/resumen")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        jwt
                                )
                )
                .andExpect(status().isOk());

        verify(cajaService).consultarResumen(99L, jwt);
    }

    // PROTEGER HISTORIAL DE CAJA

    @Test
    void debeImpedirEliminarCajaInclusoAlAdministrador()
            throws Exception {

        mvc.perform(
                        delete("/api/caja/1")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_ADMIN")
                                )
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(cajaService, movimientoService);
    }

    @Test
    void debeImpedirEliminarCajaAlCajero()
            throws Exception {

        mvc.perform(
                        delete("/api/caja/1")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_CAJERO")
                                )
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(cajaService, movimientoService);
    }

    @Test
    void noDebeConservarAutenticacionEntreSolicitudes()
            throws Exception {

        mvc.perform(
                        get("/api/caja/actual")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        tokenValido("ROLE_ADMIN")
                                )
                )
                .andExpect(status().isOk());

        mvc.perform(
                        get("/api/caja/actual")
                )
                .andExpect(status().isUnauthorized());

        verify(cajaService, times(1)).obtenerActual();
    }
}
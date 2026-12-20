package com.adayita.caja.controller;

import com.adayita.caja.dto.AperturaCajaRequest;
import com.adayita.caja.dto.CajaResponse;
import com.adayita.caja.dto.CierreCajaRequest;
import com.adayita.caja.dto.MovimientoCajaRequest;
import com.adayita.caja.dto.ResumenCajaResponse;
import com.adayita.caja.model.EstadoCaja;
import com.adayita.caja.model.TipoMovimientoCaja;
import com.adayita.caja.service.CajaService;
import com.adayita.caja.service.MovimientoCajaService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.security.authentication
        .UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class CajaControllerTest {

    private MockMvc mvc;

    private CajaService cajaService;
    private MovimientoCajaService movimientoService;

    private static final String AUTH = "Bearer token-prueba";

    private final UUID operationKey = UUID.randomUUID();

    @BeforeEach
    void configurar() {

        cajaService = mock(CajaService.class);
        movimientoService = mock(MovimientoCajaService.class);

        CajaController cajaController =
                new CajaController(cajaService);

        MovimientoCajaController movimientoController =
                new MovimientoCajaController(
                        movimientoService,
                        cajaService
                );

        mvc = MockMvcBuilders
                .standaloneSetup(
                        cajaController,
                        movimientoController
                )
                .build();
    }

    private UsernamePasswordAuthenticationToken autenticacion(
            String rol
    ) {

        var auth = new UsernamePasswordAuthenticationToken(
                "cajero",
                null,
                List.of(new SimpleGrantedAuthority(rol))
        );

        auth.setDetails(2L);

        return auth;
    }

    private String jsonApertura(int pollos, String fondo) {

        return """
                {
                    "operationKey": "%s",
                    "fondoInicial": %s,
                    "cantidadPollos": %d,
                    "stockMinimoPollos": 2
                }
                """.formatted(
                operationKey,
                fondo,
                pollos
        );
    }

    private String jsonCierre(String efectivo, String yape) {

        return """
                {
                    "operationKey": "%s",
                    "efectivoContado": %s,
                    "yapeVerificado": %s,
                    "observacion": "Cierre normal"
                }
                """.formatted(
                operationKey,
                efectivo,
                yape
        );
    }

    private String jsonMovimiento(String monto) {

        return """
                {
                    "operationKey": "%s",
                    "tipo": "EGRESO",
                    "monto": %s,
                    "motivo": "Compra de insumos"
                }
                """.formatted(
                operationKey,
                monto
        );
    }

    @Test
    void debeAbrirCajaConDatosValidos() throws Exception {

        mvc.perform(
                        post("/api/caja/apertura")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        AUTH
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonApertura(10, "100.00"))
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
                eq("cajero"),
                eq(AUTH)
        );
    }

    @Test
    void debeRechazarAperturaConPollosNegativos() throws Exception {

        mvc.perform(
                        post("/api/caja/apertura")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        AUTH
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonApertura(-1, "100.00"))
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeAbrirCajaSinPollosParaCobranzas() throws Exception {

        mvc.perform(
                        post("/api/caja/apertura")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        AUTH
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonApertura(0, "0.00"))
                )
                .andExpect(status().isCreated());

        verify(cajaService).abrirCaja(
                eq(new AperturaCajaRequest(
                        operationKey,
                        new BigDecimal("0.00"),
                        0,
                        2
                )),
                eq(2L),
                eq("cajero"),
                eq(AUTH)
        );
    }

    @Test
    void debeRechazarFondoInicialNegativo() throws Exception {

        mvc.perform(
                        post("/api/caja/apertura")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        AUTH
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonApertura(10, "-50.00"))
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeRechazarAperturaSinOperationKey() throws Exception {

        mvc.perform(
                        post("/api/caja/apertura")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        AUTH
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "fondoInicial": 100,
                                            "cantidadPollos": 10,
                                            "stockMinimoPollos": 2
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeRechazarAperturaSinIdentidadTrabajador() throws Exception {

        var auth = autenticacion("ROLE_CAJERO");

        auth.setDetails(null);

        mvc.perform(
                        post("/api/caja/apertura")
                                .principal(auth)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        AUTH
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonApertura(10, "100.00"))
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeCerrarCajaConDatosValidos() throws Exception {

        mvc.perform(
                        post("/api/caja/1/cierre")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        AUTH
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonCierre("150.00", "50.00"))
                )
                .andExpect(status().isOk());

        verify(cajaService).cerrarCaja(
                eq(1L),
                eq(new CierreCajaRequest(
                        operationKey,
                        new BigDecimal("150.00"),
                        new BigDecimal("50.00"),
                        "Cierre normal"
                )),
                eq(2L),
                eq("cajero"),
                eq(AUTH)
        );
    }

    @Test
    void debeRechazarCierreConEfectivoNegativo() throws Exception {

        mvc.perform(
                        post("/api/caja/1/cierre")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        AUTH
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonCierre("-10.00", "50.00"))
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeRechazarCierreConYapeNegativo() throws Exception {

        mvc.perform(
                        post("/api/caja/1/cierre")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        AUTH
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonCierre("150.00", "-20.00"))
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cajaService);
    }

    @Test
    void debeConsultarCajaActual() throws Exception {

        mvc.perform(
                        get("/api/caja/actual")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                )
                .andExpect(status().isOk());

        verify(cajaService).obtenerActual();
    }

    @Test
    void debeConsultarCajaPorId() throws Exception {

        mvc.perform(
                        get("/api/caja/1")
                                .principal(
                                        autenticacion("ROLE_ADMIN")
                                )
                )
                .andExpect(status().isOk());

        verify(cajaService).obtenerPorId(1L);
    }

    @Test
    void debeConsultarCajaPorFecha() throws Exception {

        mvc.perform(
                        get("/api/caja/fecha/2026-12-19")
                                .principal(
                                        autenticacion("ROLE_ADMIN")
                                )
                )
                .andExpect(status().isOk());

        verify(cajaService).obtenerPorFecha(
                LocalDate.of(2026, 12, 19)
        );
    }

    @Test
    void debeListarHistorialPorRangoDeFechas() throws Exception {

        when(cajaService.listarCajas(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31)
        )).thenReturn(List.of());

        mvc.perform(
                        get("/api/caja")
                                .principal(
                                        autenticacion("ROLE_ADMIN")
                                )
                                .param("desde", "2026-12-01")
                                .param("hasta", "2026-12-31")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(cajaService).listarCajas(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31)
        );
    }

    @Test
    void debeConsultarResumenDeCajaActual() throws Exception {

        CajaResponse actual = mock(CajaResponse.class);

        when(actual.id()).thenReturn(1L);

        when(cajaService.obtenerActual())
                .thenReturn(actual);

        ResumenCajaResponse resumen =
                new ResumenCajaResponse(
                        1L,
                        LocalDate.of(2026, 12, 19),
                        EstadoCaja.ABIERTA,
                        new BigDecimal("100"),
                        3L,
                        new BigDecimal("151"),
                        new BigDecimal("25"),
                        new BigDecimal("50"),
                        new BigDecimal("75"),
                        new BigDecimal("76"),
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        new BigDecimal("125"),
                        new BigDecimal("50")
                );

        when(cajaService.consultarResumen(1L, AUTH))
                .thenReturn(resumen);

        mvc.perform(
                        get("/api/caja/1/resumen")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        AUTH
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cajaId").value(1))
                .andExpect(jsonPath("$.totalVentas").value(151))
                .andExpect(jsonPath("$.totalEfectivo").value(25))
                .andExpect(jsonPath("$.totalYape").value(50))
                .andExpect(jsonPath("$.totalDeuda").value(76));

        verify(cajaService).consultarResumen(1L, AUTH);
    }

    @Test
    void debeImpedirQueCajeroConsulteResumenDeOtraCaja()
            throws Exception {

        CajaResponse actual = mock(CajaResponse.class);

        when(actual.id()).thenReturn(1L);

        when(cajaService.obtenerActual())
                .thenReturn(actual);

        mvc.perform(
                        get("/api/caja/99/resumen")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        AUTH
                                )
                )
                .andExpect(status().isForbidden());

        verify(cajaService, never()).consultarResumen(
                anyLong(), anyString()
        );
    }

    @Test
    void debeRegistrarMovimientoDeCaja() throws Exception {

        mvc.perform(
                        post("/api/caja/1/movimientos")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonMovimiento("20.00"))
                )
                .andExpect(status().isCreated());

        verify(movimientoService).registrarMovimiento(
                eq(1L),
                eq(new MovimientoCajaRequest(
                        operationKey,
                        TipoMovimientoCaja.EGRESO,
                        new BigDecimal("20.00"),
                        "Compra de insumos"
                )),
                eq(2L),
                eq("cajero")
        );
    }

    @Test
    void debeRechazarMovimientoConMontoCero() throws Exception {

        mvc.perform(
                        post("/api/caja/1/movimientos")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonMovimiento("0"))
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(movimientoService);
    }

    @Test
    void debeListarMovimientosPorTipo() throws Exception {

        CajaResponse actual = mock(CajaResponse.class);

        when(actual.id()).thenReturn(1L);

        when(cajaService.obtenerActual())
                .thenReturn(actual);

        when(movimientoService.listarPorTipo(
                1L, TipoMovimientoCaja.EGRESO
        )).thenReturn(List.of());

        mvc.perform(
                        get("/api/caja/1/movimientos")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                                .param("tipo", "EGRESO")
                )
                .andExpect(status().isOk());

        verify(movimientoService).listarPorTipo(
                1L,
                TipoMovimientoCaja.EGRESO
        );
    }

    @Test
    void debeImpedirConsultaDeMovimientosDeOtraCaja()
            throws Exception {

        CajaResponse actual = mock(CajaResponse.class);

        when(actual.id()).thenReturn(1L);

        when(cajaService.obtenerActual())
                .thenReturn(actual);

        mvc.perform(
                        get("/api/caja/99/movimientos")
                                .principal(
                                        autenticacion("ROLE_CAJERO")
                                )
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(movimientoService);
    }
}
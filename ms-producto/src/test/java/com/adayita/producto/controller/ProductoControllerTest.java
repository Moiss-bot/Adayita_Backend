package com.adayita.producto.controller;

import com.adayita.producto.dto.ProductoRequest;
import com.adayita.producto.dto.ProductoResponse;
import com.adayita.producto.exception.ApiExceptionHandler;
import com.adayita.producto.service.ProductoService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProductoControllerTest {

    private final ProductoService service =
            mock(ProductoService.class);

    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {

        LocalValidatorFactoryBean validator =
                new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new ProductoController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void debeListarProductos() throws Exception {

        when(service.listar(""))
                .thenReturn(List.of(producto(true)));

        mockMvc.perform(get("/api/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre")
                        .value("Pollo entero"))
                .andExpect(jsonPath("$[0].precio")
                        .value(50.00))
                .andExpect(jsonPath("$[0].cuartosPollo")
                        .value(4));
    }

    @Test
    void debeBuscarProductos() throws Exception {

        when(service.listar("pollo"))
                .thenReturn(List.of(producto(true)));

        mockMvc.perform(get("/api/productos")
                        .param("q", "pollo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre")
                        .value("Pollo entero"));

        verify(service).listar("pollo");
    }

    @Test
    void debeObtenerProducto() throws Exception {

        when(service.obtenerProducto(1L))
                .thenReturn(producto(true));

        mockMvc.perform(get("/api/productos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    void debeRegistrarProducto() throws Exception {

        when(service.crearProducto(any(ProductoRequest.class)))
                .thenReturn(producto(true));

        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "Pollo entero",
                                    "descripcion": "Pollo a la brasa",
                                    "precio": 50.00,
                                    "cuartosPollo": 4
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre")
                        .value("Pollo entero"))
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    void debeRechazarNombreVacio() throws Exception {

        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "",
                                    "precio": 50.00,
                                    "cuartosPollo": 4
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void debeRechazarPrecioNegativo() throws Exception {

        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "Pollo entero",
                                    "precio": -50.00,
                                    "cuartosPollo": 4
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void debeRechazarCuartosNegativos() throws Exception {

        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "Pollo entero",
                                    "precio": 50.00,
                                    "cuartosPollo": -4
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void debeActualizarProducto() throws Exception {

        when(service.actualizarProducto(
                eq(1L),
                any(ProductoRequest.class)
        )).thenReturn(producto(true));

        mockMvc.perform(put("/api/productos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nombre": "Pollo entero",
                                    "descripcion": "Pollo a la brasa",
                                    "precio": 50.00,
                                    "cuartosPollo": 4
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void debeDesactivarProducto() throws Exception {

        mockMvc.perform(delete("/api/productos/1"))
                .andExpect(status().isNoContent());

        verify(service).eliminarProducto(1L);
    }

    @Test
    void debeListarProductosInactivos() throws Exception {

        when(service.listarInactivos())
                .thenReturn(List.of(producto(false)));

        mockMvc.perform(get("/api/productos/inactivos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].activo").value(false));
    }

    @Test
    void debeReactivarProducto() throws Exception {

        when(service.reactivarProducto(1L))
                .thenReturn(producto(true));

        mockMvc.perform(patch("/api/productos/1/reactivar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));
    }

    private ProductoResponse producto(boolean activo) {

        return new ProductoResponse(
                1L,
                "Pollo entero",
                "Pollo a la brasa",
                new BigDecimal("50.00"),
                4,
                activo
        );
    }
}
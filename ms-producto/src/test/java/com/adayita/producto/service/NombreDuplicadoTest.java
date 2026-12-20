package com.adayita.producto.service;

import com.adayita.producto.dto.ProductoRequest;
import com.adayita.producto.mapper.ProductoMapper;
import com.adayita.producto.model.Producto;
import com.adayita.producto.repository.ProductoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NombreDuplicadoTest {

    private ProductoRepository repository;
    private ProductoServiceImpl service;

    @BeforeEach
    void configurar() {

        repository = mock(ProductoRepository.class);

        ProductoMapper mapper =
                Mappers.getMapper(ProductoMapper.class);

        service = new ProductoServiceImpl(repository, mapper);
    }

    @Test
    void crearConNombreRepetidoSeRechaza() {

        when(repository.existsByNombreIgnoreCase("Pollo entero"))
                .thenReturn(true);

        var ex = assertThrows(
                ResponseStatusException.class,
                () -> service.crearProducto(
                        request("  Pollo entero ")
                )
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        verify(repository, never()).save(any());
    }

    @Test
    void crearConNombreNuevoSeGuardaSinEspaciosExtra() {

        when(repository.save(any(Producto.class)))
                .thenAnswer(i -> i.getArgument(0));

        var resultado = service.crearProducto(
                request("  Pollo    entero ")
        );

        assertEquals("Pollo entero", resultado.nombre());
    }

    @Test
    void editarSinCambiarNombreDebePermitirse() {

        Producto actual = producto("Pollo entero");

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(actual));

        when(repository.existsByNombreIgnoreCaseAndIdNot(
                "Pollo entero", 1L
        )).thenReturn(false);

        when(repository.save(any(Producto.class)))
                .thenAnswer(i -> i.getArgument(0));

        var resultado = service.actualizarProducto(
                1L,
                request("Pollo entero")
        );

        assertEquals("Pollo entero", resultado.nombre());

        verify(repository)
                .existsByNombreIgnoreCaseAndIdNot(
                        "Pollo entero", 1L
                );
    }

    @Test
    void renombrarAUnNombreExistenteSeRechaza() {

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(
                        producto("Pollo entero")
                ));

        when(repository.existsByNombreIgnoreCaseAndIdNot(
                "Medio pollo", 1L
        )).thenReturn(true);

        var ex = assertThrows(
                ResponseStatusException.class,
                () -> service.actualizarProducto(
                        1L,
                        request("Medio pollo")
                )
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        verify(repository, never()).save(any());
    }

    private ProductoRequest request(String nombre) {

        return new ProductoRequest(
                nombre,
                "Pollo a la brasa",
                new BigDecimal("50.00"),
                4
        );
    }

    private Producto producto(String nombre) {

        Producto producto = new Producto();

        producto.setId(1L);
        producto.setNombre(nombre);
        producto.setDescripcion("Pollo a la brasa");
        producto.setPrecio(new BigDecimal("50.00"));
        producto.setCuartosPollo(4);
        producto.setActivo(true);

        return producto;
    }
}
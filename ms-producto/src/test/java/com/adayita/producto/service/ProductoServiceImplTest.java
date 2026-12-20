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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductoServiceImplTest {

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
    void debeRegistrarPolloEntero() {

        simularGuardado();

        var request = new ProductoRequest(
                "Pollo entero",
                "Pollo a la brasa",
                new BigDecimal("50.00"),
                4
        );

        var resultado = service.crearProducto(request);

        assertEquals("Pollo entero", resultado.nombre());
        assertEquals(new BigDecimal("50.00"), resultado.precio());
        assertEquals(4, resultado.cuartosPollo());
        assertTrue(resultado.activo());

        verify(repository).save(any(Producto.class));
    }

    @Test
    void debeRegistrarPorcionDePapaSinCuartosDePollo() {

        simularGuardado();

        var request = new ProductoRequest(
                "Porción de papa",
                "Papas fritas",
                new BigDecimal("7.00"),
                0
        );

        var resultado = service.crearProducto(request);

        assertEquals("Porción de papa", resultado.nombre());
        assertEquals(new BigDecimal("7.00"), resultado.precio());
        assertEquals(0, resultado.cuartosPollo());
    }

    @Test
    void debeActualizarProducto() {

        Producto existente = producto();

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(existente));

        simularGuardado();

        var cambios = new ProductoRequest(
                "Medio pollo",
                "Media porción de pollo",
                new BigDecimal("25.00"),
                2
        );

        var resultado = service.actualizarProducto(1L, cambios);

        assertEquals(1L, resultado.id());
        assertEquals("Medio pollo", resultado.nombre());
        assertEquals(new BigDecimal("25.00"), resultado.precio());
        assertEquals(2, resultado.cuartosPollo());
        assertTrue(resultado.activo());

        verify(repository).save(existente);
    }

    @Test
    void debeListarProductosActivos() {

        when(repository.findAllByActivoTrueOrderByNombreAsc())
                .thenReturn(List.of(producto()));

        var resultado = service.listar("");

        assertEquals(1, resultado.size());
        assertTrue(resultado.getFirst().activo());
    }

    @Test
    void debeBuscarProductoPorNombre() {

        when(repository
                .findByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(
                        "pollo"
                ))
                .thenReturn(List.of(producto()));

        var resultado = service.listar(" pollo ");

        assertEquals(1, resultado.size());
        assertEquals(
                "Pollo entero",
                resultado.getFirst().nombre()
        );
    }

    @Test
    void debeObtenerProductoPorId() {

        when(repository.findByIdAndActivoTrue(1L))
                .thenReturn(Optional.of(producto()));

        var resultado = service.obtenerProducto(1L);

        assertEquals(1L, resultado.id());
        assertEquals("Pollo entero", resultado.nombre());
    }

    @Test
    void debeRechazarProductoInexistente() {

        when(repository.findByIdAndActivoTrue(99L))
                .thenReturn(Optional.empty());

        var ex = assertThrows(
                ResponseStatusException.class,
                () -> service.obtenerProducto(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void debeEliminarProductoLogicamente() {

        Producto existente = producto();

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(existente));

        service.eliminarProducto(1L);

        assertFalse(existente.getActivo());

        verify(repository).save(existente);
        verify(repository, never()).delete(any(Producto.class));
        verify(repository, never()).deleteById(anyLong());
    }

    @Test
    void debeListarProductosInactivos() {

        Producto existente = producto();
        existente.setActivo(false);

        when(repository.findAllByActivoFalseOrderByNombreAsc())
                .thenReturn(List.of(existente));

        var resultado = service.listarInactivos();

        assertEquals(1, resultado.size());
        assertFalse(resultado.getFirst().activo());
    }

    @Test
    void debeReactivarProductoConElMismoId() {

        Producto existente = producto();
        existente.setActivo(false);

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(existente));

        var resultado = service.reactivarProducto(1L);

        assertTrue(resultado.activo());
        assertEquals(1L, resultado.id());

        verify(repository).save(existente);
    }

    @Test
    void debeRechazarEdicionDeProductoInactivo() {

        Producto existente = producto();
        existente.setActivo(false);

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(existente));

        var request = new ProductoRequest(
                "Pollo entero",
                "Pollo a la brasa",
                new BigDecimal("55.00"),
                4
        );

        var ex = assertThrows(
                ResponseStatusException.class,
                () -> service.actualizarProducto(1L, request)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        verify(repository, never()).save(any());
    }

    private void simularGuardado() {

        when(repository.save(any(Producto.class)))
                .thenAnswer(i -> i.getArgument(0));
    }

    private Producto producto() {

        Producto producto = new Producto();

        producto.setId(1L);
        producto.setNombre("Pollo entero");
        producto.setDescripcion("Pollo a la brasa");
        producto.setPrecio(new BigDecimal("50.00"));
        producto.setCuartosPollo(4);
        producto.setActivo(true);

        return producto;
    }
}
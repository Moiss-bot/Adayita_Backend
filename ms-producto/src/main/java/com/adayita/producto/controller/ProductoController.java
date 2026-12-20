package com.adayita.producto.controller;

import com.adayita.producto.dto.ProductoRequest;
import com.adayita.producto.dto.ProductoResponse;
import com.adayita.producto.service.ProductoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Gestión del catálogo de productos")
public class ProductoController {

    private final ProductoService service;

    public ProductoController(ProductoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar o buscar productos activos por nombre")
    public List<ProductoResponse> listar(
            @RequestParam(name = "q", defaultValue = "") String consulta) {

        return service.listar(consulta);
    }

    @GetMapping("/inactivos")
    @Operation(summary = "Listar productos inactivos")
    public List<ProductoResponse> listarInactivos() {

        return service.listarInactivos();
    }

    @GetMapping("/{id:[0-9]+}")
    @Operation(summary = "Consultar producto por ID")
    public ProductoResponse obtener(@PathVariable Long id) {

        return service.obtenerProducto(id);
    }

    @PostMapping
    @Operation(summary = "Registrar producto")
    public ResponseEntity<ProductoResponse> crear(
            @Valid @RequestBody ProductoRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.crearProducto(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar producto")
    public ProductoResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ProductoRequest request) {

        return service.actualizarProducto(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Desactivar producto")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {

        service.eliminarProducto(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reactivar")
    @Operation(summary = "Restaurar producto inactivo")
    public ProductoResponse reactivar(@PathVariable Long id) {

        return service.reactivarProducto(id);
    }
}
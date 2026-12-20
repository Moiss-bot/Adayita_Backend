package com.adayita.cliente.controller;

import com.adayita.cliente.dto.ClienteRequest;
import com.adayita.cliente.dto.ClienteResponse;
import com.adayita.cliente.service.ClienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/clientes")
@Tag(
        name = "Clientes",
        description = "Gestión de clientes de Pollería Adayita"
)
public class ClienteController {

    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar y buscar clientes activos")
    public List<ClienteResponse> listarClientes(
            @RequestParam(name = "q", required = false) String consulta
    ) {
        return service.listarClientes(consulta);
    }

    @GetMapping("/inactivos")
    @Operation(summary = "Listar clientes desactivados")
    public List<ClienteResponse> listarClientesInactivos() {
        return service.listarClientesInactivos();
    }

    @GetMapping("/{id:[0-9]+}")
    @Operation(summary = "Consultar cliente activo por ID")
    public ClienteResponse obtenerCliente(
            @PathVariable Long id
    ) {
        return service.obtenerCliente(id);
    }

    @GetMapping("/coincidencias")
    @Operation(summary = "Buscar posibles clientes duplicados")
    public List<ClienteResponse> buscarCoincidencias(
            @RequestParam String nombre,
            @RequestParam String apellido
    ) {
        return service.buscarCoincidencias(nombre, apellido);
    }

    @PostMapping
    @Operation(summary = "Registrar cliente")
    public ResponseEntity<ClienteResponse> crearCliente(
            @Valid @RequestBody ClienteRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.crearCliente(request));
    }

    @PutMapping("/{id:[0-9]+}")
    @Operation(summary = "Actualizar cliente")
    public ClienteResponse actualizarCliente(
            @PathVariable Long id,
            @Valid @RequestBody ClienteRequest request
    ) {
        return service.actualizarCliente(id, request);
    }

    @DeleteMapping("/{id:[0-9]+}")
    @Operation(summary = "Desactivar cliente")
    public ResponseEntity<Void> eliminarCliente(
            @PathVariable Long id
    ) {
        service.eliminarCliente(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id:[0-9]+}/reactivar")
    @Operation(summary = "Reactivar cliente")
    public ClienteResponse reactivarCliente(
            @PathVariable Long id
    ) {
        return service.reactivarCliente(id);
    }
}
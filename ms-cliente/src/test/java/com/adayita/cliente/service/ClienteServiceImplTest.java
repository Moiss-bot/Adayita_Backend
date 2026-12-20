package com.adayita.cliente.service;

import com.adayita.cliente.dto.ClienteRequest;
import com.adayita.cliente.dto.ClienteResponse;
import com.adayita.cliente.mapper.ClienteMapper;
import com.adayita.cliente.model.Cliente;
import com.adayita.cliente.repository.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ClienteServiceImplTest {

    private ClienteRepository repository;
    private ClienteServiceImpl service;

    @BeforeEach
    void configurar() {

        repository = mock(ClienteRepository.class);

        ClienteMapper mapper =
                Mappers.getMapper(ClienteMapper.class);

        service = new ClienteServiceImpl(repository, mapper);
    }

    private Cliente crearCliente(Long id, boolean activo) {

        Cliente cliente = new Cliente();

        cliente.setId(id);
        cliente.setNombre("Juan");
        cliente.setApellido("Pérez");
        cliente.setTelefono("987654321");
        cliente.setActivo(activo);

        return cliente;
    }

    private void configurarGuardado() {

        when(repository.save(any(Cliente.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void debeRegistrarCliente() {

        configurarGuardado();

        ClienteRequest request = new ClienteRequest(
                "Juan",
                "Pérez",
                "987654321"
        );

        ClienteResponse resultado = service.crearCliente(request);

        assertNotNull(resultado);
        assertEquals("Juan", resultado.nombre());
        assertEquals("Pérez", resultado.apellido());
        assertEquals("987654321", resultado.telefono());
        assertTrue(resultado.activo());

        verify(repository).save(any(Cliente.class));
    }

    @Test
    void debeRegistrarClienteSinTelefono() {

        configurarGuardado();

        ClienteRequest request = new ClienteRequest(
                "Juan",
                "Pérez",
                null
        );

        ClienteResponse resultado = service.crearCliente(request);

        assertNull(resultado.telefono());
        assertTrue(resultado.activo());

        verify(repository).save(any(Cliente.class));
    }

    @Test
    void debeNormalizarDatosDelCliente() {

        configurarGuardado();

        ClienteRequest request = new ClienteRequest(
                "  Juan   Carlos  ",
                "  Pérez  ",
                " 987654321 "
        );

        ClienteResponse resultado = service.crearCliente(request);

        assertEquals("Juan Carlos", resultado.nombre());
        assertEquals("Pérez", resultado.apellido());
        assertEquals("987654321", resultado.telefono());
    }

    @Test
    void debeConvertirTelefonoVacioEnNull() {

        configurarGuardado();

        ClienteRequest request = new ClienteRequest(
                "Juan",
                "Pérez",
                "   "
        );

        ClienteResponse resultado = service.crearCliente(request);

        assertNull(resultado.telefono());
    }

    @Test
    void debePermitirClientesConNombresIguales() {

        configurarGuardado();

        ClienteRequest request = new ClienteRequest(
                "Juan",
                "Pérez",
                null
        );

        service.crearCliente(request);
        service.crearCliente(request);

        verify(repository, times(2))
                .save(any(Cliente.class));
    }

    @Test
    void debeListarClientesActivos() {

        when(repository.findAllByActivoTrueOrderByNombreAscApellidoAsc())
                .thenReturn(List.of(crearCliente(1L, true)));

        List<ClienteResponse> resultado =
                service.listarClientes(null);

        assertEquals(1, resultado.size());
        assertTrue(resultado.getFirst().activo());

        verify(repository)
                .findAllByActivoTrueOrderByNombreAscApellidoAsc();
    }

    @Test
    void debeListarClientesInactivos() {

        when(repository.findAllByActivoFalseOrderByNombreAscApellidoAsc())
                .thenReturn(List.of(crearCliente(1L, false)));

        List<ClienteResponse> resultado =
                service.listarClientesInactivos();

        assertEquals(1, resultado.size());
        assertFalse(resultado.getFirst().activo());
    }

    @Test
    void debeBuscarClientePorNombre() {

        when(repository
                .findByActivoTrueAndNombreContainingIgnoreCaseOrActivoTrueAndApellidoContainingIgnoreCaseOrActivoTrueAndTelefonoContainingOrderByNombreAscApellidoAsc(
                        "Juan", "Juan", "Juan"
                ))
                .thenReturn(List.of(crearCliente(1L, true)));

        List<ClienteResponse> resultado =
                service.listarClientes("Juan");

        assertEquals(1, resultado.size());
        assertEquals("Juan", resultado.getFirst().nombre());
    }

    @Test
    void debeBuscarClientePorApellido() {

        when(repository
                .findByActivoTrueAndNombreContainingIgnoreCaseOrActivoTrueAndApellidoContainingIgnoreCaseOrActivoTrueAndTelefonoContainingOrderByNombreAscApellidoAsc(
                        "Pérez", "Pérez", "Pérez"
                ))
                .thenReturn(List.of(crearCliente(1L, true)));

        List<ClienteResponse> resultado =
                service.listarClientes("Pérez");

        assertEquals(1, resultado.size());
        assertEquals("Pérez", resultado.getFirst().apellido());
    }

    @Test
    void debeBuscarClientePorTelefono() {

        when(repository
                .findByActivoTrueAndNombreContainingIgnoreCaseOrActivoTrueAndApellidoContainingIgnoreCaseOrActivoTrueAndTelefonoContainingOrderByNombreAscApellidoAsc(
                        "987654321",
                        "987654321",
                        "987654321"
                ))
                .thenReturn(List.of(crearCliente(1L, true)));

        List<ClienteResponse> resultado =
                service.listarClientes("987654321");

        assertEquals(1, resultado.size());

        assertEquals(
                "987654321",
                resultado.getFirst().telefono()
        );
    }

    @Test
    void debeBuscarClientePorNombreCompleto() {

        when(repository.findAllByActivoTrueOrderByNombreAscApellidoAsc())
                .thenReturn(List.of(crearCliente(1L, true)));

        List<ClienteResponse> resultado =
                service.listarClientes("juan pérez");

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.getFirst().id());
    }

    @Test
    void debeObtenerClientePorId() {

        when(repository.findByIdAndActivoTrue(1L))
                .thenReturn(Optional.of(crearCliente(1L, true)));

        ClienteResponse resultado = service.obtenerCliente(1L);

        assertEquals(1L, resultado.id());
        assertEquals("Juan", resultado.nombre());
    }

    @Test
    void debeRetornar404SiClienteNoExiste() {

        when(repository.findByIdAndActivoTrue(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.obtenerCliente(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void debeActualizarCliente() {

        Cliente cliente = crearCliente(1L, true);

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(cliente));

        configurarGuardado();

        ClienteRequest request = new ClienteRequest(
                "Juan Carlos",
                "Pérez",
                "999888777"
        );

        ClienteResponse resultado =
                service.actualizarCliente(1L, request);

        assertEquals(1L, resultado.id());
        assertEquals("Juan Carlos", resultado.nombre());
        assertEquals("999888777", resultado.telefono());
        assertTrue(resultado.activo());

        verify(repository).save(cliente);
    }

    @Test
    void debeRechazarActualizacionDeClienteInactivo() {

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(crearCliente(1L, false)));

        ClienteRequest request = new ClienteRequest(
                "Juan Carlos",
                "Pérez",
                null
        );

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.actualizarCliente(1L, request)
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        verify(repository, never()).save(any(Cliente.class));
    }

    @Test
    void debeDesactivarClienteSinEliminarlo() {

        Cliente cliente = crearCliente(1L, true);

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(cliente));

        service.eliminarCliente(1L);

        assertFalse(cliente.getActivo());

        verify(repository).save(cliente);

        verify(repository, never())
                .delete(any(Cliente.class));

        verify(repository, never())
                .deleteById(anyLong());
    }

    @Test
    void debePermitirDesactivarClienteNuevamente() {

        Cliente cliente = crearCliente(1L, false);

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(cliente));

        assertDoesNotThrow(
                () -> service.eliminarCliente(1L)
        );

        assertFalse(cliente.getActivo());

        verify(repository, never()).save(any(Cliente.class));
    }

    @Test
    void debeReactivarClienteConElMismoId() {

        Cliente cliente = crearCliente(1L, false);

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(cliente));

        configurarGuardado();

        ClienteResponse resultado =
                service.reactivarCliente(1L);

        assertTrue(resultado.activo());
        assertEquals(1L, resultado.id());

        verify(repository).save(cliente);
    }

    @Test
    void debePermitirReactivarClienteYaActivo() {

        Cliente cliente = crearCliente(1L, true);

        when(repository.findOneById(1L))
                .thenReturn(Optional.of(cliente));

        ClienteResponse resultado =
                service.reactivarCliente(1L);

        assertTrue(resultado.activo());

        verify(repository, never()).save(any(Cliente.class));
    }

    @Test
    void debeEncontrarPosiblesDuplicados() {

        when(repository.findByActivoTrueAndNombreIgnoreCaseAndApellidoIgnoreCase(
                "Juan", "Pérez"
        )).thenReturn(List.of(
                crearCliente(1L, true),
                crearCliente(2L, true)
        ));

        List<ClienteResponse> resultado =
                service.buscarCoincidencias("Juan", "Pérez");

        assertEquals(2, resultado.size());

        assertTrue(
                resultado.stream()
                        .allMatch(cliente -> Boolean.TRUE.equals(cliente.activo()))
        );

        verify(repository)
                .findByActivoTrueAndNombreIgnoreCaseAndApellidoIgnoreCase(
                        "Juan", "Pérez"
                );
    }

    @Test
    void debeRechazarBusquedaDeCoincidenciasSinNombre() {

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.buscarCoincidencias("", "Pérez")
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode()
        );

        verifyNoInteractions(repository);
    }
}
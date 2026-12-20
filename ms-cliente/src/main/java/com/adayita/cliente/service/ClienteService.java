package com.adayita.cliente.service;

import com.adayita.cliente.dto.ClienteRequest;
import com.adayita.cliente.dto.ClienteResponse;

import java.util.List;

public interface ClienteService {

    List<ClienteResponse> listarClientes(String consulta);

    List<ClienteResponse> listarClientesInactivos();

    ClienteResponse obtenerCliente(Long id);

    ClienteResponse crearCliente(ClienteRequest request);

    ClienteResponse actualizarCliente(Long id, ClienteRequest request);

    void eliminarCliente(Long id);

    ClienteResponse reactivarCliente(Long id);

    List<ClienteResponse> buscarCoincidencias(
            String nombre,
            String apellido
    );
}
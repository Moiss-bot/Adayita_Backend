package com.adayita.cliente.service;

import com.adayita.cliente.model.Cliente;
import java.util.List;

public interface ClienteService {

    List<Cliente> listarClientes();

    Cliente obtenerCliente(Long id);

    Cliente crearCliente(Cliente cliente);

    Cliente actualizarCliente(Long id, Cliente cliente);

    void eliminarCliente(Long id);

    Cliente obtenerClientePorDocumento(String tipoDocumento, String numeroDocumento);
}
package com.adayita.cliente.service;

import com.adayita.cliente.dto.ClienteRequest;
import com.adayita.cliente.dto.ClienteResponse;
import com.adayita.cliente.mapper.ClienteMapper;
import com.adayita.cliente.model.Cliente;
import com.adayita.cliente.repository.ClienteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository repository;
    private final ClienteMapper mapper;

    public ClienteServiceImpl(
            ClienteRepository repository,
            ClienteMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClienteResponse> listarClientes(String consulta) {

        if (consulta == null || consulta.isBlank()) {
            return mapper.toResponseList(
                    repository.findAllByActivoTrueOrderByNombreAscApellidoAsc()
            );
        }

        String busqueda = normalizarTexto(consulta);

        // Búsqueda por nombre completo
        if (busqueda.contains(" ")) {

            String texto = busqueda.toLowerCase(Locale.ROOT);

            List<Cliente> clientes = repository
                    .findAllByActivoTrueOrderByNombreAscApellidoAsc()
                    .stream()
                    .filter(cliente -> {

                        String nombreCompleto =
                                cliente.getNombre() + " " +
                                        cliente.getApellido();

                        String apellidoNombre =
                                cliente.getApellido() + " " +
                                        cliente.getNombre();

                        String telefono = cliente.getTelefono() == null
                                ? ""
                                : cliente.getTelefono();

                        return nombreCompleto
                                .toLowerCase(Locale.ROOT)
                                .contains(texto)

                                || apellidoNombre
                                .toLowerCase(Locale.ROOT)
                                .contains(texto)

                                || telefono.contains(busqueda);
                    })
                    .toList();

            return mapper.toResponseList(clientes);
        }

        return mapper.toResponseList(
                repository
                        .findByActivoTrueAndNombreContainingIgnoreCaseOrActivoTrueAndApellidoContainingIgnoreCaseOrActivoTrueAndTelefonoContainingOrderByNombreAscApellidoAsc(
                                busqueda,
                                busqueda,
                                busqueda
                        )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClienteResponse> listarClientesInactivos() {

        return mapper.toResponseList(
                repository.findAllByActivoFalseOrderByNombreAscApellidoAsc()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponse obtenerCliente(Long id) {

        Cliente cliente = repository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente activo no encontrado"
                ));

        return mapper.toResponse(cliente);
    }

    @Override
    @Transactional
    public ClienteResponse crearCliente(ClienteRequest request) {

        Cliente cliente = mapper.toEntity(request);

        normalizar(cliente);

        cliente.setActivo(true);

        return mapper.toResponse(
                repository.save(cliente)
        );
    }

    @Override
    @Transactional
    public ClienteResponse actualizarCliente(
            Long id,
            ClienteRequest request
    ) {

        Cliente cliente = obtenerClienteBloqueado(id);

        if (!Boolean.TRUE.equals(cliente.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede actualizar un cliente desactivado"
            );
        }

        mapper.updateEntity(request, cliente);

        normalizar(cliente);

        return mapper.toResponse(
                repository.save(cliente)
        );
    }

    @Override
    @Transactional
    public void eliminarCliente(Long id) {

        Cliente cliente = obtenerClienteBloqueado(id);

        if (!Boolean.TRUE.equals(cliente.getActivo())) {
            return;
        }

        cliente.setActivo(false);

        repository.save(cliente);
    }

    @Override
    @Transactional
    public ClienteResponse reactivarCliente(Long id) {

        Cliente cliente = obtenerClienteBloqueado(id);

        if (Boolean.TRUE.equals(cliente.getActivo())) {
            return mapper.toResponse(cliente);
        }

        cliente.setActivo(true);

        return mapper.toResponse(
                repository.save(cliente)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClienteResponse> buscarCoincidencias(
            String nombre,
            String apellido
    ) {

        String nombreNormalizado = normalizarTexto(nombre);
        String apellidoNormalizado = normalizarTexto(apellido);

        if (nombreNormalizado == null ||
                apellidoNormalizado == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre y apellido son obligatorios"
            );
        }

        return mapper.toResponseList(
                repository.findByActivoTrueAndNombreIgnoreCaseAndApellidoIgnoreCase(
                        nombreNormalizado,
                        apellidoNormalizado
                )
        );
    }

    private Cliente obtenerClienteBloqueado(Long id) {

        return repository.findOneById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente no encontrado"
                ));
    }

    private void normalizar(Cliente cliente) {

        cliente.setNombre(
                normalizarTexto(cliente.getNombre())
        );

        cliente.setApellido(
                normalizarTexto(cliente.getApellido())
        );

        cliente.setTelefono(
                normalizarTexto(cliente.getTelefono())
        );
    }

    private String normalizarTexto(String valor) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        return valor.strip().replaceAll("\\s+", " ");
    }
}
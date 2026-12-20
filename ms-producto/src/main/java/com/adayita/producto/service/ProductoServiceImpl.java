package com.adayita.producto.service;

import com.adayita.producto.dto.ProductoRequest;
import com.adayita.producto.dto.ProductoResponse;
import com.adayita.producto.mapper.ProductoMapper;
import com.adayita.producto.model.Producto;
import com.adayita.producto.repository.ProductoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.RoundingMode;
import java.util.List;

@Service
public class ProductoServiceImpl implements ProductoService {

    private final ProductoRepository repository;
    private final ProductoMapper mapper;

    public ProductoServiceImpl(
            ProductoRepository repository,
            ProductoMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponse> listar(String consulta) {

        String termino = consulta == null ? "" : consulta.strip();

        List<Producto> productos;

        if (termino.isEmpty()) {
            productos = repository.findAllByActivoTrueOrderByNombreAsc();
        } else {
            productos = repository
                    .findByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(
                            termino
                    );
        }

        return mapper.toResponseList(productos);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponse> listarInactivos() {

        return mapper.toResponseList(
                repository.findAllByActivoFalseOrderByNombreAsc()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ProductoResponse obtenerProducto(Long id) {

        Producto producto = repository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Producto no encontrado"
                ));

        return mapper.toResponse(producto);
    }

    @Override
    @Transactional
    public ProductoResponse crearProducto(ProductoRequest request) {

        String nombre = limpiarNombre(request.nombre());

        validarNombreUnico(nombre, null);

        Producto producto = mapper.toEntity(request);

        producto.setNombre(nombre);
        producto.setDescripcion(normalizar(request.descripcion()));
        producto.setPrecio(
                request.precio().setScale(2, RoundingMode.UNNECESSARY)
        );
        producto.setActivo(true);

        return mapper.toResponse(repository.save(producto));
    }

    @Override
    @Transactional
    public ProductoResponse actualizarProducto(
            Long id,
            ProductoRequest request
    ) {

        Producto producto = bloquearProducto(id);

        if (!Boolean.TRUE.equals(producto.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Debes restaurar el producto antes de editarlo"
            );
        }

        String nombre = limpiarNombre(request.nombre());

        validarNombreUnico(nombre, id);

        mapper.updateEntity(request, producto);

        producto.setNombre(nombre);
        producto.setDescripcion(normalizar(request.descripcion()));
        producto.setPrecio(
                request.precio().setScale(2, RoundingMode.UNNECESSARY)
        );

        return mapper.toResponse(repository.save(producto));
    }

    @Override
    @Transactional
    public void eliminarProducto(Long id) {

        Producto producto = bloquearProducto(id);

        if (Boolean.TRUE.equals(producto.getActivo())) {
            producto.setActivo(false);
            repository.save(producto);
        }
    }

    @Override
    @Transactional
    public ProductoResponse reactivarProducto(Long id) {

        Producto producto = bloquearProducto(id);

        if (!Boolean.TRUE.equals(producto.getActivo())) {
            producto.setActivo(true);
            repository.save(producto);
        }

        return mapper.toResponse(producto);
    }

    private Producto bloquearProducto(Long id) {

        return repository.findOneById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Producto no encontrado"
                ));
    }

    private void validarNombreUnico(String nombre, Long idActual) {

        boolean existe = idActual == null
                ? repository.existsByNombreIgnoreCase(nombre)
                : repository.existsByNombreIgnoreCaseAndIdNot(
                nombre,
                idActual
        );

        if (existe) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un producto llamado \"" + nombre + "\""
            );
        }
    }

    private String limpiarNombre(String nombre) {
        return nombre.strip().replaceAll("\\s+", " ");
    }

    private String normalizar(String valor) {
        return valor == null || valor.isBlank()
                ? null
                : valor.strip();
    }
}
package com.adayita.inventario.service;

import com.adayita.inventario.dto.*;
import com.adayita.inventario.mapper.InventarioMapper;
import com.adayita.inventario.mapper.MovimientoInventarioMapper;
import com.adayita.inventario.model.*;
import com.adayita.inventario.repository.InventarioRepository;
import com.adayita.inventario.repository.MovimientoInventarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class InventarioServiceImpl
        implements InventarioService {

    private static final ZoneId ZONA_PERU =
            ZoneId.of("America/Lima");

    private static final int CUARTOS_POR_POLLO = 4;
    private static final int STOCK_MINIMO_DEFAULT = 8;

    private final InventarioRepository inventarioRepository;
    private final MovimientoInventarioRepository movimientoRepository;
    private final InventarioMapper inventarioMapper;
    private final MovimientoInventarioMapper movimientoMapper;
    private final InventarioIdempotenteService idempotenteService;

    public InventarioServiceImpl(
            InventarioRepository inventarioRepository,
            MovimientoInventarioRepository movimientoRepository,
            InventarioMapper inventarioMapper,
            MovimientoInventarioMapper movimientoMapper,
            InventarioIdempotenteService idempotenteService
    ) {
        this.inventarioRepository = inventarioRepository;
        this.movimientoRepository = movimientoRepository;
        this.inventarioMapper = inventarioMapper;
        this.movimientoMapper = movimientoMapper;
        this.idempotenteService = idempotenteService;
    }

    // CONSULTAR INVENTARIO

    @Override
    public InventarioResponse obtenerActual() {

        return obtenerPorFecha(LocalDate.now(ZONA_PERU));
    }

    @Override
    public InventarioResponse obtenerPorId(Long id) {

        return inventarioMapper.toResponse(
                buscarInventario(id)
        );
    }

    @Override
    public InventarioResponse obtenerPorFecha(LocalDate fecha) {

        Inventario inventario = inventarioRepository
                .findByFecha(fecha)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe inventario para la fecha indicada"
                ));

        return inventarioMapper.toResponse(inventario);
    }

    @Override
    public List<InventarioResponse> listar(
            LocalDate desde,
            LocalDate hasta
    ) {

        if (desde == null && hasta == null) {
            return inventarioMapper.toResponseList(
                    inventarioRepository.findAllByOrderByFechaDesc()
            );
        }

        if (desde == null || hasta == null
                || desde.isAfter(hasta)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El rango de fechas no es válido"
            );
        }

        return inventarioMapper.toResponseList(
                inventarioRepository
                        .findByFechaBetweenOrderByFechaDesc(
                                desde,
                                hasta
                        )
        );
    }

    // REGISTRAR INVENTARIO INICIAL

    @Override
    @Transactional
    public MovimientoInventarioResponse registrarInicial(
            InventarioInicialRequest request,
            Long usuarioId
    ) {

        idempotenteService.bloquearOperaciones();

        int cantidad = convertirACuartos(
                request.cantidadPollos()
        );

        int stockMinimo = request.stockMinimoPollos() == null
                ? STOCK_MINIMO_DEFAULT
                : convertirACuartos(request.stockMinimoPollos());

        Optional<MovimientoInventario> existente =
                idempotenteService.buscarOperacion(
                        request.operationKey()
                );

        if (existente.isPresent()) {

            MovimientoInventario movimiento = existente.get();

            idempotenteService.validarOperacionExistente(
                    movimiento,
                    movimiento.getInventario().getId(),
                    TipoMovimiento.INICIAL,
                    cantidad,
                    null,
                    null,
                    null,
                    usuarioId
            );

            if (!Objects.equals(
                    movimiento.getInventario().getStockMinimo(),
                    stockMinimo
            )) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La clave ya fue utilizada con otro stock mínimo"
                );
            }

            return movimientoMapper.toResponse(movimiento);
        }

        LocalDate fecha = LocalDate.now(ZONA_PERU);

        if (inventarioRepository.existsByFecha(fecha)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un inventario registrado para hoy"
            );
        }

        Inventario inventario = new Inventario();

        inventario.setFecha(fecha);
        inventario.setCuartosIniciales(cantidad);
        inventario.setCuartosDisponibles(cantidad);
        inventario.setStockMinimo(stockMinimo);
        inventario.setEstado(EstadoInventario.ABIERTO);
        inventario.setUsuarioAperturaId(usuarioId);
        inventario.setFechaApertura(Instant.now());

        inventarioRepository.save(inventario);

        return registrarMovimiento(
                inventario,
                request.operationKey(),
                null,
                null,
                TipoMovimiento.INICIAL,
                cantidad,
                0,
                cantidad,
                null,
                usuarioId
        );
    }

    // PRODUCCIÓN ADICIONAL

    @Override
    @Transactional
    public MovimientoInventarioResponse agregarProduccion(
            Long inventarioId,
            ProduccionAdicionalRequest request,
            Long usuarioId
    ) {

        return modificarStock(
                inventarioId,
                request.operationKey(),
                null,
                null,
                TipoMovimiento.PRODUCCION_ADICIONAL,
                convertirACuartos(request.cantidadPollos()),
                normalizarMotivo(request.motivo()),
                usuarioId
        );
    }

    // AJUSTES MANUALES

    @Override
    @Transactional
    public MovimientoInventarioResponse ajustarInventario(
            Long inventarioId,
            AjusteInventarioRequest request,
            Long usuarioId
    ) {

        if (request.tipo() != TipoMovimiento.AJUSTE_ENTRADA
                && request.tipo() != TipoMovimiento.AJUSTE_SALIDA) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El tipo de ajuste no es válido"
            );
        }

        return modificarStock(
                inventarioId,
                request.operationKey(),
                null,
                null,
                request.tipo(),
                request.cantidadCuartos(),
                normalizarMotivo(request.motivo()),
                usuarioId
        );
    }

    // DESCONTAR STOCK POR VENTA

    @Override
    @Transactional
    public MovimientoInventarioResponse descontarStock(
            Long inventarioId,
            DescuentoStockRequest request,
            Long usuarioId
    ) {

        return modificarStock(
                inventarioId,
                request.operationKey(),
                null,
                request.ventaId(),
                TipoMovimiento.DESCUENTO_VENTA,
                request.cantidadCuartos(),
                null,
                usuarioId
        );
    }

    // REPONER STOCK POR ANULACIÓN

    @Override
    @Transactional
    public MovimientoInventarioResponse reponerStock(
            Long inventarioId,
            ReposicionStockRequest request,
            Long usuarioId
    ) {

        idempotenteService.bloquearOperaciones();

        MovimientoInventario original = movimientoRepository
                .findByOperationKey(request.operacionOrigenKey())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe el descuento original"
                ));

        if (original.getTipo() != TipoMovimiento.DESCUENTO_VENTA) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La operación original no corresponde a una venta"
            );
        }

        if (!Objects.equals(
                original.getVentaId(),
                request.ventaId()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La operación original pertenece a otra venta"
            );
        }

        if (!Objects.equals(
                original.getInventario().getId(),
                inventarioId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La operación pertenece a otro inventario"
            );
        }

        return modificarStock(
                inventarioId,
                request.operationKey(),
                request.operacionOrigenKey(),
                request.ventaId(),
                TipoMovimiento.REPOSICION_ANULACION,
                original.getCantidadCuartos(),
                normalizarMotivo(request.motivo()),
                usuarioId
        );
    }

    // CERRAR INVENTARIO

    @Override
    @Transactional
    public MovimientoInventarioResponse cerrarInventario(
            Long inventarioId,
            CierreInventarioRequest request,
            Long usuarioId
    ) {

        idempotenteService.bloquearOperaciones();

        Optional<MovimientoInventario> existente =
                idempotenteService.buscarOperacion(
                        request.operationKey()
                );

        if (existente.isPresent()) {

            MovimientoInventario movimiento = existente.get();

            idempotenteService.validarOperacionExistente(
                    movimiento,
                    inventarioId,
                    TipoMovimiento.CIERRE,
                    0,
                    null,
                    null,
                    null,
                    usuarioId
            );

            return movimientoMapper.toResponse(movimiento);
        }

        Inventario inventario =
                buscarInventarioBloqueado(inventarioId);

        validarInventarioAbierto(inventario);

        inventario.setEstado(EstadoInventario.CERRADO);
        inventario.setUsuarioCierreId(usuarioId);
        inventario.setFechaCierre(Instant.now());

        inventarioRepository.save(inventario);

        int stock = inventario.getCuartosDisponibles();

        return registrarMovimiento(
                inventario,
                request.operationKey(),
                null,
                null,
                TipoMovimiento.CIERRE,
                0,
                stock,
                stock,
                null,
                usuarioId
        );
    }

    // HISTORIAL DE MOVIMIENTOS

    @Override
    public List<MovimientoInventarioResponse> listarMovimientos(
            Long inventarioId
    ) {

        buscarInventario(inventarioId);

        return movimientoMapper.toResponseList(
                movimientoRepository
                        .findByInventario_IdOrderByFechaHoraDescIdDesc(
                                inventarioId
                        )
        );
    }

    @Override
    public List<MovimientoInventarioResponse>
    listarMovimientosPorUsuario(Long usuarioId) {

        return movimientoMapper.toResponseList(
                movimientoRepository
                        .findByUsuarioIdOrderByFechaHoraDescIdDesc(
                                usuarioId
                        )
        );
    }

    @Override
    public List<MovimientoInventarioResponse>
    listarMovimientosPorVenta(Long ventaId) {

        return movimientoMapper.toResponseList(
                movimientoRepository
                        .findByVentaIdOrderByFechaHoraDescIdDesc(
                                ventaId
                        )
        );
    }

    // MÉTODO CENTRAL PARA MODIFICAR STOCK

    private MovimientoInventarioResponse modificarStock(
            Long inventarioId,
            UUID operationKey,
            UUID operacionOrigenKey,
            Long ventaId,
            TipoMovimiento tipo,
            int cantidad,
            String motivo,
            Long usuarioId
    ) {

        idempotenteService.bloquearOperaciones();

        Optional<MovimientoInventario> existente =
                idempotenteService.buscarOperacion(operationKey);

        if (existente.isPresent()) {

            MovimientoInventario movimiento = existente.get();

            idempotenteService.validarOperacionExistente(
                    movimiento,
                    inventarioId,
                    tipo,
                    cantidad,
                    ventaId,
                    operacionOrigenKey,
                    motivo,
                    usuarioId
            );

            return movimientoMapper.toResponse(movimiento);
        }

        Inventario inventario =
                buscarInventarioBloqueado(inventarioId);

        validarInventarioAbierto(inventario);

        if (cantidad <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La cantidad debe ser mayor a cero"
            );
        }

        if (tipo == TipoMovimiento.REPOSICION_ANULACION) {
            idempotenteService.validarReposicionUnica(
                    operacionOrigenKey
            );
        }

        int stockAnterior = inventario.getCuartosDisponibles();

        int stockNuevo;

        switch (tipo) {

            case PRODUCCION_ADICIONAL,
                 AJUSTE_ENTRADA,
                 REPOSICION_ANULACION ->

                    stockNuevo = sumarStock(
                            stockAnterior,
                            cantidad
                    );

            case DESCUENTO_VENTA,
                 AJUSTE_SALIDA -> {

                if (stockAnterior < cantidad) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Stock de pollo insuficiente"
                    );
                }

                stockNuevo = stockAnterior - cantidad;
            }

            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tipo de movimiento no permitido"
            );
        }

        inventario.setCuartosDisponibles(stockNuevo);

        inventarioRepository.save(inventario);

        return registrarMovimiento(
                inventario,
                operationKey,
                operacionOrigenKey,
                ventaId,
                tipo,
                cantidad,
                stockAnterior,
                stockNuevo,
                motivo,
                usuarioId
        );
    }

    // REGISTRAR MOVIMIENTO

    private MovimientoInventarioResponse registrarMovimiento(
            Inventario inventario,
            UUID operationKey,
            UUID operacionOrigenKey,
            Long ventaId,
            TipoMovimiento tipo,
            int cantidad,
            int stockAnterior,
            int stockNuevo,
            String motivo,
            Long usuarioId
    ) {

        MovimientoInventario movimiento =
                new MovimientoInventario();

        movimiento.setInventario(inventario);
        movimiento.setOperationKey(operationKey);
        movimiento.setOperacionOrigenKey(operacionOrigenKey);
        movimiento.setVentaId(ventaId);
        movimiento.setTipo(tipo);
        movimiento.setCantidadCuartos(cantidad);
        movimiento.setStockAnterior(stockAnterior);
        movimiento.setStockNuevo(stockNuevo);
        movimiento.setMotivo(motivo);
        movimiento.setUsuarioId(usuarioId);
        return movimientoMapper.toResponse(
                movimientoRepository.save(movimiento)
        );
    }

    // MÉTODOS AUXILIARES

    private Inventario buscarInventario(Long id) {

        return inventarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Inventario no encontrado"
                ));
    }

    private Inventario buscarInventarioBloqueado(Long id) {

        return inventarioRepository.findOneById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Inventario no encontrado"
                ));
    }

    private void validarInventarioAbierto(
            Inventario inventario
    ) {

        if (inventario.getEstado() != EstadoInventario.ABIERTO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El inventario se encuentra cerrado"
            );
        }
    }

    private int convertirACuartos(int cantidadPollos) {

        try {
            return Math.multiplyExact(
                    cantidadPollos,
                    CUARTOS_POR_POLLO
            );

        } catch (ArithmeticException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La cantidad de pollos supera el límite permitido"
            );
        }
    }

    private int sumarStock(int stock, int cantidad) {

        try {
            return Math.addExact(stock, cantidad);

        } catch (ArithmeticException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Se superó el límite máximo de inventario"
            );
        }
    }

    private String normalizarMotivo(String motivo) {

        return motivo == null || motivo.isBlank()
                ? null
                : motivo.strip();
    }
}
package com.adayita.ventas.service;

import com.adayita.ventas.client.ClienteClient;
import com.adayita.ventas.client.ProductoClient;
import com.adayita.ventas.client.InventarioClient;

import com.adayita.ventas.dto.*;
import com.adayita.ventas.model.*;
import com.adayita.ventas.mapper.VentaMapper;

import com.adayita.ventas.repository.VentaRepository;
import com.adayita.ventas.repository.PagoRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class VentaServiceImpl implements VentaService {

    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;

    private final ClienteClient clienteClient;
    private final ProductoClient productoClient;
    private final InventarioClient inventarioClient;

    private final VentaMapper ventaMapper;

    private final VentaRequestHashService hashService;
    private final VentaOperacionService operacionService;
    private final VentaPersistenciaService persistenciaService;

    private final InventarioReconciliacionService
            reconciliacionService;

    public VentaServiceImpl(
            VentaRepository ventaRepository,
            PagoRepository pagoRepository,
            ClienteClient clienteClient,
            ProductoClient productoClient,
            InventarioClient inventarioClient,
            VentaMapper ventaMapper,
            VentaRequestHashService hashService,
            VentaOperacionService operacionService,
            VentaPersistenciaService persistenciaService,
            InventarioReconciliacionService reconciliacionService
    ) {
        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
        this.clienteClient = clienteClient;
        this.productoClient = productoClient;
        this.inventarioClient = inventarioClient;
        this.ventaMapper = ventaMapper;
        this.hashService = hashService;
        this.operacionService = operacionService;
        this.persistenciaService = persistenciaService;
        this.reconciliacionService = reconciliacionService;
    }

    // REGISTRAR VENTA

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public VentaResponse crearVenta(
            CrearVentaRequest request,
            Long usuarioId,
            String usuarioNombre,
            String authorization
    ) {

        validarUsuario(
                usuarioId,
                usuarioNombre,
                authorization
        );

        validarSolicitud(request);

        String requestHash =
                hashService.generarHash(request);

        ResultadoReservaVenta reserva =
                operacionService.reservarConResultado(
                        request.operationKey(),
                        requestHash,
                        usuarioId
                );

        VentaOperacion operacion = reserva.operacion();

        // EVITAR DUPLICAR UNA VENTA

        if (!reserva.nueva()) {

            return recuperarOperacion(operacion);
        }

        Venta confirmada;

        try {

            // CONSULTAR INVENTARIO ACTUAL

            InventarioDTO inventario =
                    inventarioClient.obtenerInventarioActual(
                            authorization
                    );

            validarInventario(inventario);

            // CONSTRUIR VENTA

            Venta venta = new Venta();

            venta.setOperationKey(
                    request.operationKey()
            );

            venta.setUsuarioId(usuarioId);

            venta.setUsuarioNombre(
                    usuarioNombre.strip()
            );

            venta.setInventarioId(
                    inventario.id()
            );

            venta.setEstado(
                    EstadoVenta.EN_PROCESO
            );

            // CONSULTAR CLIENTE

            asignarCliente(
                    venta,
                    request.clienteId(),
                    authorization
            );

            // CALCULAR PRODUCTOS Y PRECIOS

            construirDetalles(
                    venta,
                    request.detalles(),
                    authorization
            );

            // VALIDAR STOCK

            if (venta.getTotalCuartos()
                    > inventario.cuartosDisponibles()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Stock de pollo insuficiente"
                );
            }

            // PREPARAR Y VALIDAR PAGOS

            List<Pago> pagosIniciales =
                    construirPagos(
                            request.pagos(),
                            venta
                    );

            validarPagos(
                    venta,
                    pagosIniciales
            );

            // GUARDAR VENTA EN PROCESO

            Venta guardada =
                    persistenciaService.guardarVenta(
                            venta,
                            request.operationKey()
                    );

            // RECUPERAR OPERACION ACTUALIZADA

            operacion =
                    operacionService.obtenerOperacion(
                            request.operationKey(),
                            usuarioId
                    );

            // DESCONTAR INVENTARIO

            boolean inventarioConfirmado =
                    reconciliacionService.reconciliarDescuento(
                            guardada,
                            operacion,
                            authorization
                    );

            if (!inventarioConfirmado) {

                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "No se pudo confirmar el inventario"
                );
            }

            // REGISTRAR CONFIRMACION DE INVENTARIO

            operacionService.confirmarInventario(
                    request.operationKey()
            );

            // CONFIRMAR VENTA Y PAGOS

            confirmada =
                    persistenciaService.confirmarVenta(
                            request.operationKey(),
                            guardada.getId(),
                            pagosIniciales
                    );

        } catch (RuntimeException ex) {

            gestionarError(
                    request.operationKey(),
                    usuarioId,
                    ex
            );

            throw ex;
        }

        // La transacción REQUIRES_NEW de confirmarVenta ya terminó.
        // Recargar mediante el EntityGraph de detalles antes de mapear la respuesta.
        Venta ventaConfirmada =
                persistenciaService.obtenerVenta(confirmada.getId());

        return construirResponse(ventaConfirmada);
    }

    // ASIGNAR CLIENTE

    private void asignarCliente(
            Venta venta,
            Long clienteId,
            String authorization
    ) {

        if (clienteId == null) {

            venta.setClienteNombre(
                    "CLIENTE GENERAL"
            );

            return;
        }

        ClienteDTO cliente =
                clienteClient.obtenerCliente(
                        clienteId,
                        authorization
                );

        if (cliente == null
                || !Objects.equals(
                cliente.id(),
                clienteId
        )
                || !Boolean.TRUE.equals(
                cliente.activo()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cliente no disponible"
            );
        }

        venta.setClienteId(cliente.id());

        venta.setClienteNombre(
                cliente.nombreCompleto()
        );
    }

    // CONSTRUIR DETALLES DE VENTA

    private void construirDetalles(
            Venta venta,
            List<DetalleVentaRequest> detalles,
            String authorization
    ) {

        Map<Long, Integer> cantidades =
                new TreeMap<>();

        for (DetalleVentaRequest detalle : detalles) {

            cantidades.merge(
                    detalle.productoId(),
                    detalle.cantidad(),
                    Math::addExact
            );
        }

        BigDecimal total =
                BigDecimal.ZERO.setScale(2);

        int totalCuartos = 0;

        for (Map.Entry<Long, Integer> entry
                : cantidades.entrySet()) {

            Long productoId = entry.getKey();

            Integer cantidad = entry.getValue();

            ProductoDTO producto =
                    productoClient.obtenerProducto(
                            productoId,
                            authorization
                    );

            validarProducto(
                    producto,
                    productoId
            );

            BigDecimal precio =
                    producto.precio().setScale(
                            2,
                            RoundingMode.UNNECESSARY
                    );

            BigDecimal subtotal =
                    precio.multiply(
                            BigDecimal.valueOf(cantidad)
                    );

            int cuartos =
                    Math.multiplyExact(
                            producto.cuartosPollo(),
                            cantidad
                    );

            VentaDetalle detalle =
                    new VentaDetalle();

            detalle.setProductoId(
                    producto.id()
            );

            detalle.setProductoNombre(
                    producto.nombre()
            );

            detalle.setCantidad(cantidad);

            detalle.setPrecioUnitario(precio);

            detalle.setSubtotal(subtotal);

            detalle.setCuartosPollo(
                    producto.cuartosPollo()
            );

            detalle.setTotalCuartos(cuartos);

            venta.agregarDetalle(detalle);

            total = total.add(subtotal);

            totalCuartos = Math.addExact(
                    totalCuartos,
                    cuartos
            );
        }

        if (total.signum() <= 0
                || total.precision() > 14) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El total de la venta es inválido"
            );
        }

        venta.setTotal(total);

        venta.setTotalCuartos(totalCuartos);
    }

    // CONSTRUIR PAGOS INICIALES

    private List<Pago> construirPagos(
            List<RegistrarPagoRequest> requests,
            Venta venta
    ) {

        List<Pago> pagos = new ArrayList<>();

        if (requests == null) {
            return pagos;
        }

        for (RegistrarPagoRequest request : requests) {

            Pago pago = new Pago();

            pago.setOperationKey(
                    request.operationKey()
            );

            pago.setMonto(
                    request.monto().setScale(
                            2,
                            RoundingMode.UNNECESSARY
                    )
            );

            pago.setMetodoPago(
                    request.metodoPago()
            );

            pago.setUsuarioId(
                    venta.getUsuarioId()
            );

            pago.setUsuarioNombre(
                    venta.getUsuarioNombre()
            );

            pago.setObservacion(
                    normalizarTexto(
                            request.observacion()
                    )
            );

            pagos.add(pago);
        }

        return pagos;
    }

    // VALIDAR PAGOS

    private void validarPagos(
            Venta venta,
            List<Pago> pagos
    ) {

        BigDecimal totalPagado =
                BigDecimal.ZERO;

        Set<UUID> claves =
                new HashSet<>();

        for (Pago pago : pagos) {

            if (!claves.add(
                    pago.getOperationKey()
            )) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Existen claves de pago repetidas"
                );
            }

            if (pagoRepository.existsByOperationKey(
                    pago.getOperationKey()
            )) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La clave de pago ya fue utilizada"
                );
            }

            totalPagado =
                    totalPagado.add(
                            pago.getMonto()
                    );
        }

        if (totalPagado.compareTo(
                venta.getTotal()
        ) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El pago supera el total de la venta"
            );
        }

        BigDecimal deuda =
                venta.getTotal().subtract(
                        totalPagado
                );

        if (deuda.signum() > 0
                && venta.getClienteId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe registrar un cliente para una venta con deuda"
            );
        }
    }

    // RECUPERAR OPERACION EXISTENTE

    private VentaResponse recuperarOperacion(
            VentaOperacion operacion
    ) {

        return switch (operacion.getEstado()) {

            case COMPLETADA -> {

                if (operacion.getVentaId() == null) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Operación sin venta vinculada"
                    );
                }

                yield obtenerVenta(
                        operacion.getVentaId()
                );
            }

            case EN_PROCESO ->
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "La venta está siendo procesada"
                    );

            case REQUIERE_REVISION ->
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "La venta requiere revisión. No registre otra venta"
                    );

            case FALLIDA ->
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "La operación anterior no fue completada"
                    );
        };
    }

    // GESTIONAR ERRORES

    private void gestionarError(
            UUID operationKey,
            Long usuarioId,
            RuntimeException error
    ) {

        try {

            VentaOperacion operacion =
                    operacionService.obtenerOperacion(
                            operationKey,
                            usuarioId
                    );

            if (operacion.getEstado()
                    == EstadoVentaOperacion.COMPLETADA
                    || operacion.getEstado()
                    == EstadoVentaOperacion.FALLIDA) {

                return;
            }

            String mensaje =
                    "No se pudo completar el procesamiento de la venta";

            if (operacion.getVentaId() == null
                    && !operacion.isInventarioConfirmado()) {

                operacionService.marcarFallida(
                        operationKey,
                        mensaje
                );

            } else {

                operacionService.marcarRevision(
                        operationKey,
                        mensaje
                );

                persistenciaService.marcarRevision(
                        operationKey
                );
            }

        } catch (RuntimeException ex) {

            if (ex != error) {
                error.addSuppressed(ex);
            }
        }
    }

    // OBTENER VENTA POR ID

    @Override
    @Transactional(readOnly = true)
    public VentaResponse obtenerVenta(
            Long ventaId
    ) {

        Venta venta =
                persistenciaService.obtenerVenta(
                        ventaId
                );

        return construirResponse(venta);
    }

    // LISTAR VENTAS

    @Override
    @Transactional(readOnly = true)
    public List<VentaResponse> listarVentas() {

        return ventaRepository
                .findAllByOrderByFechaDescIdDesc()
                .stream()
                .map(this::construirResponse)
                .toList();
    }

    // LISTAR VENTAS POR CLIENTE

    @Override
    @Transactional(readOnly = true)
    public List<VentaResponse> listarPorCliente(
            Long clienteId
    ) {

        return ventaRepository
                .findByClienteIdOrderByFechaDescIdDesc(
                        clienteId
                )
                .stream()
                .map(this::construirResponse)
                .toList();
    }

    // LISTAR VENTAS POR TRABAJADOR

    @Override
    @Transactional(readOnly = true)
    public List<VentaResponse> listarPorUsuario(
            Long usuarioId
    ) {

        return ventaRepository
                .findByUsuarioIdOrderByFechaDescIdDesc(
                        usuarioId
                )
                .stream()
                .map(this::construirResponse)
                .toList();
    }

    // LISTAR VENTAS CON DEUDA

    @Override
    @Transactional(readOnly = true)
    public List<VentaResponse> listarPendientes() {

        return ventaRepository
                .findByEstadoOrderByFechaDescIdDesc(
                        EstadoVenta.CONFIRMADA
                )
                .stream()
                .map(this::construirResponse)
                .filter(venta ->
                        venta.deuda().signum() > 0
                )
                .toList();
    }

    // LISTAR DEUDAS POR CLIENTE

    @Override
    @Transactional(readOnly = true)
    public List<VentaResponse> listarPendientesPorCliente(
            Long clienteId
    ) {

        return ventaRepository
                .findByClienteIdAndEstadoOrderByFechaDescIdDesc(
                        clienteId,
                        EstadoVenta.CONFIRMADA
                )
                .stream()
                .map(this::construirResponse)
                .filter(venta ->
                        venta.deuda().signum() > 0
                )
                .toList();
    }

    // CONSULTAR POR CLAVE DE OPERACION

    @Override
    @Transactional(readOnly = true)
    public VentaResponse obtenerPorOperationKey(
            UUID operationKey,
            Long usuarioId
    ) {

        VentaOperacion operacion =
                operacionService.obtenerOperacion(
                        operationKey,
                        usuarioId
                );

        return recuperarOperacion(operacion);
    }

    // ANULAR VENTA

    @Override
    public VentaResponse anularVenta(
            Long ventaId,
            AnularVentaRequest request,
            Long usuarioId,
            String usuarioNombre,
            String authorization
    ) {

        // Pendiente de implementar la reserva persistente
        // de anulaciones y la politica de devoluciones.

        throw new ResponseStatusException(
                HttpStatus.NOT_IMPLEMENTED,
                "La anulación de ventas todavía no está habilitada"
        );
    }

    // CONSTRUIR RESPUESTA

    private VentaResponse construirResponse(
            Venta venta
    ) {

        List<Pago> pagos =
                pagoRepository
                        .findByVenta_IdOrderByFechaPagoAscIdAsc(
                                venta.getId()
                        );

        BigDecimal totalEfectivo =
                BigDecimal.ZERO.setScale(2);

        BigDecimal totalYape =
                BigDecimal.ZERO.setScale(2);

        for (Pago pago : pagos) {

            switch (pago.getMetodoPago()) {

                case EFECTIVO ->
                        totalEfectivo =
                                totalEfectivo.add(
                                        pago.getMonto()
                                );

                case YAPE ->
                        totalYape =
                                totalYape.add(
                                        pago.getMonto()
                                );
            }
        }

        BigDecimal totalPagado =
                totalEfectivo.add(totalYape);

        BigDecimal deuda =
                venta.getTotal().subtract(
                        totalPagado
                );

        EstadoPago estadoPago;

        if (deuda.signum() <= 0) {

            estadoPago = EstadoPago.PAGADO;

        } else if (totalPagado.signum() > 0) {

            estadoPago = EstadoPago.PARCIAL;

        } else {

            estadoPago = EstadoPago.PENDIENTE;
        }

        return ventaMapper.toResponse(
                venta,
                pagos,
                totalPagado,
                totalEfectivo,
                totalYape,
                deuda,
                estadoPago
        );
    }

    // VALIDAR SOLICITUD

    private void validarSolicitud(
            CrearVentaRequest request
    ) {

        if (request == null
                || request.operationKey() == null
                || request.detalles() == null
                || request.detalles().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Datos de venta incompletos"
            );
        }

        if (request.clienteId() != null
                && request.clienteId() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cliente inválido"
            );
        }

        for (DetalleVentaRequest detalle
                : request.detalles()) {

            if (detalle == null
                    || detalle.productoId() == null
                    || detalle.productoId() <= 0
                    || detalle.cantidad() == null
                    || detalle.cantidad() <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Detalle de venta inválido"
                );
            }
        }

        if (request.pagos() != null) {

            Set<UUID> claves = new HashSet<>();

            for (RegistrarPagoRequest pago
                    : request.pagos()) {

                if (pago == null
                        || pago.operationKey() == null
                        || pago.monto() == null
                        || pago.monto().signum() <= 0
                        || pago.monto().scale() > 2
                        || pago.metodoPago() == null
                        || (pago.observacion() != null
                        && pago.observacion().length() > 250)) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Datos de pago inválidos"
                    );
                }

                if (!claves.add(pago.operationKey())) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Claves de pago repetidas"
                    );
                }
            }
        }
    }

    // VALIDAR INVENTARIO

    private void validarInventario(
            InventarioDTO inventario
    ) {

        if (inventario == null
                || inventario.id() == null
                || inventario.cuartosDisponibles() == null
                || inventario.cuartosDisponibles() < 0
                || !"ABIERTO".equals(
                inventario.estado()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Debe abrir el inventario antes de registrar ventas"
            );
        }
    }

    // VALIDAR PRODUCTO

    private void validarProducto(
            ProductoDTO producto,
            Long productoId
    ) {

        if (producto == null
                || !Objects.equals(
                producto.id(),
                productoId
        )
                || !Boolean.TRUE.equals(
                producto.activo()
        )
                || producto.nombre() == null
                || producto.nombre().isBlank()
                || producto.precio() == null
                || producto.precio().signum() <= 0
                || producto.cuartosPollo() == null
                || producto.cuartosPollo() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Producto no disponible: " + productoId
            );
        }
    }

    // VALIDAR USUARIO

    private void validarUsuario(
            Long usuarioId,
            String usuarioNombre,
            String authorization
    ) {

        if (usuarioId == null
                || usuarioId <= 0
                || usuarioNombre == null
                || usuarioNombre.isBlank()
                || usuarioNombre.strip().length() > 50
                || authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado"
            );
        }
    }

    private String normalizarTexto(
            String texto
    ) {

        return texto == null || texto.isBlank()
                ? null
                : texto.strip();
    }
}
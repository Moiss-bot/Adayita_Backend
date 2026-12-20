package com.adayita.ventas.service;

import com.adayita.ventas.dto.HistorialVentas;
import com.adayita.ventas.dto.VentaResponse;
import com.adayita.ventas.mapper.VentaMapper;
import com.adayita.ventas.model.EstadoPago;
import com.adayita.ventas.model.EstadoVenta;
import com.adayita.ventas.model.MetodoPago;
import com.adayita.ventas.model.Pago;
import com.adayita.ventas.model.Venta;
import com.adayita.ventas.repository.PagoRepository;
import com.adayita.ventas.repository.VentaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class HistorialVentaService {

    private static final ZoneId ZONA_PERU =
            ZoneId.of("America/Lima");

    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;
    private final VentaMapper ventaMapper;

    public HistorialVentaService(
            VentaRepository ventaRepository,
            PagoRepository pagoRepository,
            VentaMapper ventaMapper
    ) {
        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
        this.ventaMapper = ventaMapper;
    }

    // CONSULTAR HISTORIAL PAGINADO

    public HistorialVentas consultarHistorial(
            LocalDate desde,
            LocalDate hasta,
            Long clienteId,
            Long usuarioId,
            Long productoId,
            MetodoPago metodoPago,
            EstadoPago estadoPago,
            int pagina,
            int tamano
    ) {

        validarPaginacion(pagina, tamano);

        List<VentaResponse> ventas =
                consultarVentas(
                        desde,
                        hasta,
                        clienteId,
                        usuarioId,
                        productoId,
                        metodoPago,
                        estadoPago
                );

        long totalElementos = ventas.size();

        int totalPaginas = (int) Math.ceil(
                (double) totalElementos / tamano
        );

        int inicio = (int) Math.min(
                (long) pagina * tamano,
                totalElementos
        );

        int fin = (int) Math.min(
                (long) inicio + tamano,
                totalElementos
        );

        List<VentaResponse> contenido =
                ventas.subList(inicio, fin);

        BigDecimal totalMonto =
                sumarMonto(ventas);

        BigDecimal totalPagado =
                sumarPagado(ventas);

        BigDecimal totalEfectivo =
                sumarEfectivo(ventas);

        BigDecimal totalYape =
                sumarYape(ventas);

        BigDecimal totalDeuda =
                sumarDeuda(ventas);

        return new HistorialVentas(
                contenido,
                pagina,
                tamano,
                totalElementos,
                totalPaginas,
                totalElementos,
                totalMonto,
                totalPagado,
                totalEfectivo,
                totalYape,
                totalDeuda
        );
    }

    // CONSULTAR VENTAS CON FILTROS

    public List<VentaResponse> consultarVentas(
            LocalDate desde,
            LocalDate hasta,
            Long clienteId,
            Long usuarioId,
            Long productoId,
            MetodoPago metodoPago,
            EstadoPago estadoPago
    ) {

        validarFechas(desde, hasta);

        validarId(clienteId, "Cliente");
        validarId(usuarioId, "Trabajador");
        validarId(productoId, "Producto");

        Instant inicio = desde
                .atStartOfDay(ZONA_PERU)
                .toInstant();

        Instant fin = hasta
                .plusDays(1)
                .atStartOfDay(ZONA_PERU)
                .toInstant();

        return ventaRepository
                .findByEstadoAndFechaGreaterThanEqualAndFechaLessThanOrderByFechaDescIdDesc(
                        EstadoVenta.CONFIRMADA,
                        inicio,
                        fin
                )
                .stream()

                // FILTRO POR CLIENTE

                .filter(venta ->
                        clienteId == null
                                || Objects.equals(
                                venta.getClienteId(),
                                clienteId
                        )
                )

                // FILTRO POR TRABAJADOR

                .filter(venta ->
                        usuarioId == null
                                || Objects.equals(
                                venta.getUsuarioId(),
                                usuarioId
                        )
                )

                // FILTRO POR PRODUCTO

                .filter(venta ->
                        productoId == null
                                || venta.getDetalles()
                                .stream()
                                .anyMatch(detalle ->
                                        Objects.equals(
                                                detalle.getProductoId(),
                                                productoId
                                        )
                                )
                )

                .map(this::construirResponse)

                // FILTRO POR METODO DE PAGO

                .filter(venta ->
                        metodoPago == null
                                || venta.pagos()
                                .stream()
                                .anyMatch(pago ->
                                        pago.metodoPago()
                                                == metodoPago
                                )
                )

                // FILTRO POR ESTADO DE PAGO

                .filter(venta ->
                        estadoPago == null
                                || venta.estadoPago()
                                == estadoPago
                )

                .toList();
    }

    // CONSULTAR HISTORIAL POR PERIODO

    public HistorialVentas consultarPorPeriodo(
            int dias,
            int pagina,
            int tamano
    ) {

        if (dias != 1
                && dias != 7
                && dias != 15
                && dias != 30) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los periodos permitidos son 1, 7, 15 y 30 dias"
            );
        }

        LocalDate hoy =
                LocalDate.now(ZONA_PERU);

        LocalDate desde =
                hoy.minusDays(dias - 1L);

        return consultarHistorial(
                desde,
                hoy,
                null,
                null,
                null,
                null,
                null,
                pagina,
                tamano
        );
    }

    // CONSTRUIR RESPUESTA DE VENTA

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

    // CALCULAR TOTALES DEL HISTORIAL

    private BigDecimal sumarMonto(
            List<VentaResponse> ventas
    ) {

        return ventas.stream()
                .map(VentaResponse::total)
                .reduce(
                        BigDecimal.ZERO.setScale(2),
                        BigDecimal::add
                );
    }

    private BigDecimal sumarPagado(
            List<VentaResponse> ventas
    ) {

        return ventas.stream()
                .map(VentaResponse::totalPagado)
                .reduce(
                        BigDecimal.ZERO.setScale(2),
                        BigDecimal::add
                );
    }

    private BigDecimal sumarEfectivo(
            List<VentaResponse> ventas
    ) {

        return ventas.stream()
                .map(VentaResponse::totalEfectivo)
                .reduce(
                        BigDecimal.ZERO.setScale(2),
                        BigDecimal::add
                );
    }

    private BigDecimal sumarYape(
            List<VentaResponse> ventas
    ) {

        return ventas.stream()
                .map(VentaResponse::totalYape)
                .reduce(
                        BigDecimal.ZERO.setScale(2),
                        BigDecimal::add
                );
    }

    private BigDecimal sumarDeuda(
            List<VentaResponse> ventas
    ) {

        return ventas.stream()
                .map(VentaResponse::deuda)
                .reduce(
                        BigDecimal.ZERO.setScale(2),
                        BigDecimal::add
                );
    }

    // VALIDAR RANGO DE FECHAS

    private void validarFechas(
            LocalDate desde,
            LocalDate hasta
    ) {

        if (desde == null || hasta == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar las fechas desde y hasta"
            );
        }

        if (desde.isAfter(hasta)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha inicial no puede superar la fecha final"
            );
        }
    }

    // VALIDAR PAGINACION

    private void validarPaginacion(
            int pagina,
            int tamano
    ) {

        if (pagina < 0
                || tamano < 1
                || tamano > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Parametros de paginacion invalidos"
            );
        }
    }

    // VALIDAR IDENTIFICADORES

    private void validarId(
            Long id,
            String campo
    ) {

        if (id != null && id <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    campo + " invalido"
            );
        }
    }
}
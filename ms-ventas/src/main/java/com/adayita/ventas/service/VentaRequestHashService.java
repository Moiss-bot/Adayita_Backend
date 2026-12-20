package com.adayita.ventas.service;

import com.adayita.ventas.dto.CrearVentaRequest;
import com.adayita.ventas.dto.DetalleVentaRequest;
import com.adayita.ventas.dto.RegistrarPagoRequest;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class VentaRequestHashService {

    private final ObjectMapper objectMapper;

    public VentaRequestHashService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String generarHash(CrearVentaRequest request) {

        TreeMap<Long, Integer> productos = new TreeMap<>();

        for (DetalleVentaRequest detalle : request.detalles()) {

            productos.merge(
                    detalle.productoId(),
                    detalle.cantidad(),
                    Math::addExact
            );
        }

        List<DetalleNormalizado> detalles = productos
                .entrySet()
                .stream()
                .map(entry -> new DetalleNormalizado(
                        entry.getKey(),
                        entry.getValue()
                ))
                .toList();

        List<PagoNormalizado> pagos =
                request.pagos() == null
                        ? List.of()
                        : request.pagos()
                          .stream()
                          .map(this::normalizarPago)
                          .sorted(Comparator.comparing(
                                  PagoNormalizado::operationKey
                          ))
                          .toList();

        VentaNormalizada venta = new VentaNormalizada(
                request.clienteId(),
                detalles,
                pagos
        );

        return calcularHash(venta);
    }

    public String generarHashPago(
            Long ventaId,
            RegistrarPagoRequest request
    ) {

        CobroNormalizado cobro = new CobroNormalizado(
                ventaId,
                normalizarPago(request)
        );

        return calcularHash(cobro);
    }

    private PagoNormalizado normalizarPago(
            RegistrarPagoRequest pago
    ) {

        return new PagoNormalizado(
                pago.operationKey(),
                pago.monto().stripTrailingZeros(),
                pago.metodoPago().name(),
                normalizarTexto(pago.observacion())
        );
    }

    private String normalizarTexto(String texto) {

        if (texto == null || texto.isBlank()) {
            return null;
        }

        return texto.strip();
    }

    private String calcularHash(Object contenido) {

        try {

            String json = objectMapper
                    .writeValueAsString(contenido);

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    json.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (JsonProcessingException |
                 NoSuchAlgorithmException ex) {

            throw new IllegalStateException(
                    "No se pudo generar la huella de la operación",
                    ex
            );
        }
    }

    private record DetalleNormalizado(
            Long productoId,
            Integer cantidad
    ) {
    }

    private record PagoNormalizado(
            UUID operationKey,
            BigDecimal monto,
            String metodoPago,
            String observacion
    ) {
    }

    private record VentaNormalizada(
            Long clienteId,
            List<DetalleNormalizado> detalles,
            List<PagoNormalizado> pagos
    ) {
    }

    private record CobroNormalizado(
            Long ventaId,
            PagoNormalizado pago
    ) {
    }
}
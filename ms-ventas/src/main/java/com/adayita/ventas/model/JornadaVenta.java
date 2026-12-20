package com.adayita.ventas.model;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "jornadas_venta")
@Getter
@Setter
@NoArgsConstructor
public class JornadaVenta {

    @Id
    @Column(name = "caja_id", nullable = false)
    private Long cajaId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(
            name = "inventario_id",
            unique = true
    )
    private Long inventarioId;

    @Column(
            name = "apertura_operation_key",
            nullable = false,
            unique = true
    )
    private UUID aperturaOperationKey;

    @Column(
            name = "cierre_operation_key",
            unique = true
    )
    private UUID cierreOperationKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoJornadaVenta estado =
            EstadoJornadaVenta.ABIERTA;

    @Column(name = "fecha_apertura", nullable = false)
    private Instant fechaApertura;

    @Column(name = "fecha_solicitud_cierre")
    private Instant fechaSolicitudCierre;

    @Column(name = "fecha_cierre")
    private Instant fechaCierre;

    // Resumen definitivo de la jornada

    @Column(name = "cantidad_ventas")
    private Long cantidadVentas;

    @Column(
            name = "total_ventas",
            precision = 12,
            scale = 2
    )
    private BigDecimal totalVentas;

    @Column(
            name = "total_efectivo",
            precision = 12,
            scale = 2
    )
    private BigDecimal totalEfectivo;

    @Column(
            name = "total_yape",
            precision = 12,
            scale = 2
    )
    private BigDecimal totalYape;

    @Column(
            name = "total_deuda",
            precision = 12,
            scale = 2
    )
    private BigDecimal totalDeuda;

    @Version
    @Setter(AccessLevel.NONE)
    private Long version;
}
package com.adayita.caja.model;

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
@Table(name = "cajas")
@Getter
@Setter
@NoArgsConstructor
public class Caja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @Column(nullable = false, updatable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private TipoCaja tipo = TipoCaja.VENTAS;

    @Column(
            name = "apertura_operation_key",
            nullable = false,
            unique = true,
            updatable = false
    )
    private UUID aperturaOperationKey;

    @Column(
            name = "cierre_operation_key",
            unique = true
    )
    private UUID cierreOperationKey;

    @Column(name = "inventario_id", unique = true)
    private Long inventarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoCaja estado =
            EstadoCaja.APERTURA_EN_PROCESO;

    // Datos de apertura

    @Column(
            name = "fondo_inicial",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal fondoInicial = BigDecimal.ZERO;

    @Column(name = "cuartos_iniciales", nullable = false)
    private Integer cuartosIniciales;

    @Column(name = "stock_minimo", nullable = false)
    private Integer stockMinimo;

    @Column(name = "usuario_apertura_id", nullable = false)
    private Long usuarioAperturaId;

    @Column(
            name = "usuario_apertura_nombre",
            nullable = false,
            length = 100
    )
    private String usuarioAperturaNombre;

    @Column(name = "fecha_apertura")
    private Instant fechaApertura;

    @Column(
            name = "fecha_registro",
            nullable = false,
            updatable = false
    )
    @Setter(AccessLevel.NONE)
    private Instant fechaRegistro;

    // Resumen de ventas al cierre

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

    // Movimientos manuales

    @Column(
            name = "total_ingresos",
            precision = 12,
            scale = 2
    )
    private BigDecimal totalIngresos;

    @Column(
            name = "total_egresos",
            precision = 12,
            scale = 2
    )
    private BigDecimal totalEgresos;

    // Cuadre de efectivo

    @Column(
            name = "efectivo_esperado",
            precision = 12,
            scale = 2
    )
    private BigDecimal efectivoEsperado;

    @Column(
            name = "efectivo_contado",
            precision = 12,
            scale = 2
    )
    private BigDecimal efectivoContado;

    @Column(
            name = "diferencia_efectivo",
            precision = 12,
            scale = 2
    )
    private BigDecimal diferenciaEfectivo;

    // Cuadre de Yape

    @Column(
            name = "yape_verificado",
            precision = 12,
            scale = 2
    )
    private BigDecimal yapeVerificado;

    @Column(
            name = "diferencia_yape",
            precision = 12,
            scale = 2
    )
    private BigDecimal diferenciaYape;

    // Datos del cierre

    @Column(name = "usuario_cierre_id")
    private Long usuarioCierreId;

    @Column(name = "usuario_cierre_nombre", length = 100)
    private String usuarioCierreNombre;

    @Column(name = "fecha_solicitud_cierre")
    private Instant fechaSolicitudCierre;

    @Column(name = "fecha_cierre")
    private Instant fechaCierre;

    @Column(length = 250)
    private String observacion;

    @Column(name = "mensaje_error", length = 500)
    private String mensajeError;

    @Version
    @Setter(AccessLevel.NONE)
    private Long version;

    @PrePersist
    private void prePersist() {

        if (fechaRegistro == null) {
            fechaRegistro = Instant.now();
        }
    }
}
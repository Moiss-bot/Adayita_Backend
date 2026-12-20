package com.adayita.ventas.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pagos", indexes = {
        @Index(name = "idx_pagos_venta",
                columnList = "venta_id"),
        @Index(name = "idx_pagos_fecha",
                columnList = "fecha_pago"),
        @Index(name = "idx_pagos_usuario",
                columnList = "usuario_id"),
        @Index(name = "idx_pagos_metodo",
                columnList = "metodo_pago"),
        @Index(name = "idx_pagos_caja",
                columnList = "caja_id")
})
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "operation_key", nullable = false,
            unique = true, updatable = false)
    private UUID operationKey;

    @Column(name = "caja_id", updatable = false)
    private Long cajaId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal monto;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 20)
    private MetodoPago metodoPago;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "usuario_nombre",
            nullable = false, length = 50)
    private String usuarioNombre;

    @Column(name = "fecha_pago", nullable = false, updatable = false)
    private Instant fechaPago;

    @Column(name = "observacion", length = 250)
    private String observacion;

    public Pago() {
    }

    @PrePersist
    public void prePersist() {

        if (fechaPago == null) {
            fechaPago = PeruTime.ahora();
        }
    }

    public Long getId() {
        return id;
    }

    public UUID getOperationKey() {
        return operationKey;
    }

    public void setOperationKey(UUID operationKey) {
        this.operationKey = operationKey;
    }

    public Long getCajaId() {
        return cajaId;
    }

    public void setCajaId(Long cajaId) {
        this.cajaId = cajaId;
    }

    public Venta getVenta() {
        return venta;
    }

    public void setVenta(Venta venta) {
        this.venta = venta;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public MetodoPago getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(MetodoPago metodoPago) {
        this.metodoPago = metodoPago;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public void setUsuarioNombre(String usuarioNombre) {
        this.usuarioNombre = usuarioNombre;
    }

    public Instant getFechaPago() {
        return fechaPago;
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = observacion;
    }
}
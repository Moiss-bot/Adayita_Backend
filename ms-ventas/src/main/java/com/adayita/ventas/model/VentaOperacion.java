package com.adayita.ventas.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "venta_operaciones", indexes = {
        @Index(name = "idx_venta_operaciones_venta",
                columnList = "venta_id"),
        @Index(name = "idx_venta_operaciones_estado",
                columnList = "estado"),
        @Index(name = "idx_venta_operaciones_caja_estado",
                columnList = "caja_id, estado")
})
public class VentaOperacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "operation_key", nullable = false,
            unique = true, updatable = false)
    private UUID operationKey;

    @Column(name = "caja_id", updatable = false)
    private Long cajaId;

    @Column(name = "request_hash", nullable = false,
            length = 64, updatable = false)
    private String requestHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoVentaOperacion estado =
            EstadoVentaOperacion.EN_PROCESO;

    @Column(name = "venta_id")
    private Long ventaId;

    @Column(name = "usuario_id", nullable = false, updatable = false)
    private Long usuarioId;

    @Column(name = "inventario_operation_key", unique = true)
    private UUID inventarioOperationKey;

    @Column(name = "inventario_confirmado", nullable = false)
    private boolean inventarioConfirmado = false;

    @Column(name = "mensaje_error", length = 500)
    private String mensajeError;

    @Column(name = "fecha_creacion", nullable = false,
            updatable = false)
    private Instant fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private Instant fechaActualizacion;

    @Version
    private Long version;

    public VentaOperacion() {
    }

    @PrePersist
    public void prePersist() {

        Instant ahora = PeruTime.ahora();

        if (fechaCreacion == null) {
            fechaCreacion = ahora;
        }

        fechaActualizacion = ahora;
    }

    @PreUpdate
    public void preUpdate() {

        fechaActualizacion = PeruTime.ahora();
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

    public String getRequestHash() {
        return requestHash;
    }

    public void setRequestHash(String requestHash) {
        this.requestHash = requestHash;
    }

    public EstadoVentaOperacion getEstado() {
        return estado;
    }

    public void setEstado(EstadoVentaOperacion estado) {
        this.estado = estado;
    }

    public Long getVentaId() {
        return ventaId;
    }

    public void setVentaId(Long ventaId) {
        this.ventaId = ventaId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public UUID getInventarioOperationKey() {
        return inventarioOperationKey;
    }

    public void setInventarioOperationKey(
            UUID inventarioOperationKey
    ) {
        this.inventarioOperationKey = inventarioOperationKey;
    }

    public boolean isInventarioConfirmado() {
        return inventarioConfirmado;
    }

    public void setInventarioConfirmado(
            boolean inventarioConfirmado
    ) {
        this.inventarioConfirmado = inventarioConfirmado;
    }

    public String getMensajeError() {
        return mensajeError;
    }

    public void setMensajeError(String mensajeError) {
        this.mensajeError = mensajeError;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public Instant getFechaActualizacion() {
        return fechaActualizacion;
    }

    public Long getVersion() {
        return version;
    }
}
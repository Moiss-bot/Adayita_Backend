package com.adayita.inventario.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "movimientos_inventario",
        indexes = {
                @Index(
                        name = "idx_movimiento_inventario",
                        columnList = "inventario_id"
                ),
                @Index(
                        name = "idx_movimiento_venta",
                        columnList = "venta_id"
                )
        }
)
public class MovimientoInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventario_id", nullable = false)
    private Inventario inventario;

    @Column(
            name = "operation_key",
            nullable = false,
            unique = true,
            updatable = false
    )
    private UUID operationKey;

    @Column(
            name = "operacion_origen_key",
            unique = true,
            updatable = false
    )
    private UUID operacionOrigenKey;

    @Column(name = "venta_id")
    private Long ventaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoMovimiento tipo;

    @Column(name = "cantidad_cuartos", nullable = false)
    private Integer cantidadCuartos;

    @Column(name = "stock_anterior", nullable = false)
    private Integer stockAnterior;

    @Column(name = "stock_nuevo", nullable = false)
    private Integer stockNuevo;

    @Column(length = 250)
    private String motivo;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(
            name = "fecha_hora",
            nullable = false,
            updatable = false
    )
    private Instant fechaHora;

    public MovimientoInventario() {
    }

    @PrePersist
    public void prePersist() {
        if (fechaHora == null) {
            fechaHora = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Inventario getInventario() {
        return inventario;
    }

    public void setInventario(Inventario inventario) {
        this.inventario = inventario;
    }

    public UUID getOperationKey() {
        return operationKey;
    }

    public void setOperationKey(UUID operationKey) {
        this.operationKey = operationKey;
    }

    public UUID getOperacionOrigenKey() {
        return operacionOrigenKey;
    }

    public void setOperacionOrigenKey(UUID operacionOrigenKey) {
        this.operacionOrigenKey = operacionOrigenKey;
    }

    public Long getVentaId() {
        return ventaId;
    }

    public void setVentaId(Long ventaId) {
        this.ventaId = ventaId;
    }

    public TipoMovimiento getTipo() {
        return tipo;
    }

    public void setTipo(TipoMovimiento tipo) {
        this.tipo = tipo;
    }

    public Integer getCantidadCuartos() {
        return cantidadCuartos;
    }

    public void setCantidadCuartos(Integer cantidadCuartos) {
        this.cantidadCuartos = cantidadCuartos;
    }

    public Integer getStockAnterior() {
        return stockAnterior;
    }

    public void setStockAnterior(Integer stockAnterior) {
        this.stockAnterior = stockAnterior;
    }

    public Integer getStockNuevo() {
        return stockNuevo;
    }

    public void setStockNuevo(Integer stockNuevo) {
        this.stockNuevo = stockNuevo;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Instant getFechaHora() {
        return fechaHora;
    }
}